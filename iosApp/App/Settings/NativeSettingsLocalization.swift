import Foundation

// The app's language setting can differ from the device's preferred language.
private let nativeSettingsBundles = ["fa", "ru"].reduce(into: [String: Bundle]()) { bundles, language in
    if let url = Bundle.main.url(forResource: language, withExtension: "lproj") {
        bundles[language] = Bundle(url: url)
    }
}

func nativeSettingsTranslation(_ english: String, language: String) -> String? {
    nativeSettingsBundles[language]?.localizedString(forKey: english, value: english, table: nil)
}
