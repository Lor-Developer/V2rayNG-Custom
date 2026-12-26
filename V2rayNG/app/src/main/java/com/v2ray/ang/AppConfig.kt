package com.v2ray.ang

object AppConfig {
    const val ANG_PACKAGE = BuildConfig.APPLICATION_ID
    const val TAG = "SelaVPN"

    const val DEFAULT_SUBSCRIPTION_ID = "__default_subscription__"

    const val PREF_PER_APP_PROXY = "pref_per_app_proxy"
    const val PREF_PER_APP_PROXY_SET = "pref_per_app_proxy_set"
    const val PREF_BYPASS_APPS = "pref_bypass_apps"
    const val PREF_ROUTING_DOMAIN_STRATEGY = "pref_routing_domain_strategy"
    const val PREF_ROUTING_RULESET = "pref_routing_ruleset"
    const val PREF_LANGUAGE = "pref_language"
    const val PREF_APP_LOCALE_MIGRATED = "pref_app_locale_migrated"
    const val PREF_UI_MODE_NIGHT = "pref_ui_mode_night"
    const val PREF_DYNAMIC_COLOR = "pref_dynamic_color"

    const val KEY_SELA_ROUTING = "sela_routing_mode"
    const val KEY_SELA_AUTO_CONNECT = "sela_auto_connect"
    const val KEY_SELA_AUTO_SERVER = "sela_auto_server"

    const val EXTRA_REFRESH_AFTER_IMPORT = "$ANG_PACKAGE.extra.REFRESH_AFTER_IMPORT"

    const val APP_URL = ""
    const val APP_API_URL = ""
    const val TG_CHANNEL_URL = "https://t.me/Sela_Vpn"
    const val DELAY_TEST_URL = "https://www.gstatic.com/generate_204"

    const val LOOPBACK = "127.0.0.1"
    const val PORT_SOCKS = "10808"
    const val DEFAULT_PORT = 443
    const val DEFAULT_SECURITY = "auto"
    const val TLS = "tls"
    const val REALITY = "reality"
    const val WIREGUARD_LOCAL_MTU = "1420"

    const val VMESS = "vmess://"
    const val CUSTOM = ""
    const val SHADOWSOCKS = "ss://"
    const val SOCKS = "socks://"
    const val SOCKS4 = "socks4://"
    const val SOCKS5 = "socks5://"
    const val HTTP = "http://"
    const val VLESS = "vless://"
    const val TROJAN = "trojan://"
    const val WIREGUARD = "wireguard://"
    const val HYSTERIA2 = "hysteria2://"
    const val HYSTERIA = "hysteria://"
    const val HY2 = "hy2://"
    const val MASQUE = "masque://"
}
