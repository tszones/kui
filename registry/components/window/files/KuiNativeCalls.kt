package dev.kui.components.window

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.reflect.Method
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Optional
import java.util.concurrent.ConcurrentHashMap
import java.util.function.Function

/**
 * Calls functions of the operating system without a library or a compiled helper.
 *
 * It uses `java.lang.foreign`, which is part of Java 21 and newer. Everything goes through
 * reflection, so that this file compiles with JDK 17 and [isAvailable] is `false` there.
 *
 * Pointers are plain `Long`s. That is how x64 and arm64 pass them.
 */
internal object KuiNativeCalls {
    private val foreign: Foreign? = try {
        Foreign()
    } catch (_: ReflectiveOperationException) {
        null
    } catch (_: LinkageError) {
        null
    } catch (_: RuntimeException) {
        // Native access is turned off for this app.
        null
    }

    val isAvailable: Boolean get() = foreign != null

    /** The function [name] of [library], for example `user32`. It throws when there is none. */
    fun function(library: String, name: String, returns: Class<*>?, vararg parameters: Class<*>): MethodHandle =
        checkNotNull(foreign).function(library, name, returns, parameters)

    /** The address of the variable [name] of [library]. */
    fun address(library: String, name: String): Long = checkNotNull(foreign).address(library, name)

    /**
     * The address of a C function that calls [body] with its arguments. It is never freed.
     *
     * [body] must not throw, because that ends the process.
     */
    fun callback(returns: Class<*>, vararg parameters: Class<*>, body: (Array<Any?>) -> Any): Long {
        // By way of a JDK interface, because its method keeps its name when an app is shrunk.
        val apply = MethodHandles.lookup().findVirtual(
            Function::class.java,
            "apply",
            MethodType.methodType(Any::class.java, Any::class.java),
        )
        val target = apply
            .bindTo(Function<Any?, Any?> { @Suppress("UNCHECKED_CAST") body(it as Array<Any?>) })
            .asType(MethodType.methodType(Any::class.java, Array<Any?>::class.java))
            .asCollector(Array<Any?>::class.java, parameters.size)
            .asType(MethodType.methodType(returns, parameters))
        return checkNotNull(foreign).callback(target, returns, parameters)
    }

    /** The [size] bytes at [address], in the byte order of this computer. */
    fun memory(address: Long, size: Long): ByteBuffer = checkNotNull(foreign).memory(address, size)

    /** New zeroed memory that is never freed, as its address and its content. */
    fun allocate(size: Long): Pair<Long, ByteBuffer> = checkNotNull(foreign).allocate(size)

    private val texts = ConcurrentHashMap<String, Long>()

    /** The address of [text] as a C string. Every text stays in memory, so use it for names. */
    fun text(text: String): Long = texts.getOrPut(text) {
        val bytes = text.encodeToByteArray()
        val (address, memory) = allocate(bytes.size + 1L)
        memory.put(bytes)
        address
    }
}

private class Foreign {
    private val linkerClass = type("Linker")
    private val layoutClass = type("MemoryLayout")
    private val segmentClass = type("MemorySegment")
    private val arenaClass = type("Arena")
    private val descriptorClass = type("FunctionDescriptor")
    private val lookupClass = type("SymbolLookup")
    private val layoutsClass = java.lang.reflect.Array.newInstance(layoutClass, 0).javaClass
    private val noOptions = java.lang.reflect.Array.newInstance(type("Linker\$Option"), 0)

    private val linker = linkerClass.getMethod("nativeLinker").invoke(null)
    private val arena = arenaClass.getMethod("global").invoke(null)

    private val find: Method = lookupClass.getMethod("find", String::class.java)
    private val address: Method = segmentClass.getMethod("address")
    private val ofAddress: Method = segmentClass.getMethod("ofAddress", Long::class.java)
    private val reinterpret: Method = segmentClass.getMethod("reinterpret", Long::class.java)
    private val asByteBuffer: Method = segmentClass.getMethod("asByteBuffer")

    private fun type(name: String) = Class.forName("java.lang.foreign.$name")

    private fun layout(type: Class<*>): Any = type("ValueLayout").getField(
        when (type) {
            Long::class.java -> "JAVA_LONG"
            Int::class.java -> "JAVA_INT"
            Double::class.java -> "JAVA_DOUBLE"
            else -> error("No layout for $type")
        },
    ).get(null)

    private fun descriptor(returns: Class<*>?, parameters: Array<out Class<*>>): Any {
        val layouts = java.lang.reflect.Array.newInstance(layoutClass, parameters.size)
        parameters.forEachIndexed { index, parameter -> java.lang.reflect.Array.set(layouts, index, layout(parameter)) }
        return if (returns == null) {
            descriptorClass.getMethod("ofVoid", layoutsClass).invoke(null, layouts)
        } else {
            descriptorClass.getMethod("of", layoutClass, layoutsClass).invoke(null, layout(returns), layouts)
        }
    }

    fun function(library: String, name: String, returns: Class<*>?, parameters: Array<out Class<*>>): MethodHandle {
        val symbol = symbol(library, name)
        return linkerClass
            .getMethod("downcallHandle", segmentClass, descriptorClass, noOptions.javaClass)
            .invoke(linker, symbol, descriptor(returns, parameters), noOptions) as MethodHandle
    }

    fun address(library: String, name: String): Long = address.invoke(symbol(library, name)) as Long

    private fun symbol(library: String, name: String): Any {
        val lookup = lookupClass.getMethod("libraryLookup", String::class.java, arenaClass).invoke(null, library, arena)
        return (find.invoke(lookup, name) as Optional<*>).get()
    }

    fun callback(target: MethodHandle, returns: Class<*>, parameters: Array<out Class<*>>): Long {
        val stub = linkerClass
            .getMethod("upcallStub", MethodHandle::class.java, descriptorClass, arenaClass, noOptions.javaClass)
            .invoke(linker, target, descriptor(returns, parameters), arena, noOptions)
        return address.invoke(stub) as Long
    }

    fun memory(address: Long, size: Long): ByteBuffer {
        val segment = reinterpret.invoke(ofAddress.invoke(null, address), size)
        return (asByteBuffer.invoke(segment) as ByteBuffer).order(ByteOrder.nativeOrder())
    }

    fun allocate(size: Long): Pair<Long, ByteBuffer> {
        val segment = arenaClass.getMethod("allocate", Long::class.java, Long::class.java).invoke(arena, size, 16L)
        return address.invoke(segment) as Long to
            (asByteBuffer.invoke(segment) as ByteBuffer).order(ByteOrder.nativeOrder())
    }
}
