package com.zhousl.aether.platform

import com.zhousl.aether.data.AppLanguage
import com.zhousl.aether.shared.BuildConfig
import java.util.Locale

actual fun platformAppVersion(): String = BuildConfig.APP_VERSION_NAME

actual fun applyPlatformAppLanguage(language: AppLanguage) {
    Locale.setDefault(Locale.forLanguageTag(language.languageTag))
}

