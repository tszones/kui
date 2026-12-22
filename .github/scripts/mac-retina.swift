// Turns on a mode with two pixels per point, if the screen has one. `swift mac-retina.swift`
import CoreGraphics
import Foundation

let display = CGMainDisplayID()
let options = [kCGDisplayShowDuplicateLowResolutionModes: kCFBooleanTrue] as CFDictionary
let modes = CGDisplayCopyAllDisplayModes(display, options) as! [CGDisplayMode]
for mode in modes { print("\(mode.width) x \(mode.height) points, \(mode.pixelWidth) x \(mode.pixelHeight) pixels") }
guard let mode = modes.filter({ $0.pixelWidth == 2 * $0.width && $0.width >= 960 }).max(by: { $0.width < $1.width }) else {
    print("No mode with two pixels per point")
    exit(1)
}
var config: CGDisplayConfigRef?
CGBeginDisplayConfiguration(&config)
CGConfigureDisplayWithDisplayMode(config, display, mode, nil)
print("Now \(mode.width) x \(mode.height) points: \(CGCompleteDisplayConfiguration(config, .forSession).rawValue)")
