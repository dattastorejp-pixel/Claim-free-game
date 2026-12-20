package com.example.ui.util

import com.example.model.StoreType

object StoreUsernameDetector {

    private val GENERIC_LABELS = setOf(
        "sign in", "signin", "log in", "login", "sign up", "signup", "register",
        "account", "my account", "your account", "profile", "my profile",
        "store", "free", "games", "free games", "menu", "home", "search",
        "cart", "wishlist", "library", "help", "support", "settings",
        "language", "download", "install", "join", "get", "discover", "browse",
        "community", "news", "about", "epic", "epic games", "epic games store",
        "steam", "gog", "gog.com", "itch.io", "itchio", "humble", "humble bundle",
        "humble store", "indiegala", "prime", "prime gaming", "amazon", "luna",
        "null", "undefined", "guest", "anonymous", "user", "hello", "hi",
        "welcome", "account & lists", "sign in to epic games", "sign in to steam",
        "hello, sign in", "returns & orders", "try prime", "manage", "log out",
        "logout", "sign out", "signout"
    )

    private val GREETING_PREFIX = Regex("^(hello|hi|welcome|hey)[,\\s]+", RegexOption.IGNORE_CASE)
    private val CONTROL_CHARS = Regex("[\\u0000-\\u001F\\u007F]")
    private val MULTI_SPACE = Regex("\\s+")

    fun detectAccountStore(host: String): StoreType? {
        val norm = host.trim().lowercase()
        if (norm.isBlank()) return null
        return when {
            norm == "epicgames.com" || norm.endsWith(".epicgames.com") -> StoreType.EPIC
            norm == "steampowered.com" || norm.endsWith(".steampowered.com") ||
                norm == "steamcommunity.com" || norm.endsWith(".steamcommunity.com") -> StoreType.STEAM
            norm == "gog.com" || norm.endsWith(".gog.com") -> StoreType.GOG
            norm == "itch.io" || norm.endsWith(".itch.io") -> StoreType.ITCHIO
            norm == "humblebundle.com" || norm.endsWith(".humblebundle.com") -> StoreType.HUMBLE
            norm == "indiegala.com" || norm.endsWith(".indiegala.com") -> StoreType.INDIEGALA
            norm == "gaming.amazon.com" || norm.endsWith(".gaming.amazon.com") ||
                norm == "luna.amazon.com" || norm == "amazon.com" || norm.endsWith(".amazon.com") -> StoreType.PRIME
            else -> null
        }
    }

    fun sanitizeDetectedUsername(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        var cleaned = raw
            .replace(CONTROL_CHARS, " ")
            .replace(MULTI_SPACE, " ")
            .trim()
            .trim('"', '\'', '`', ',', '.', ';', ':')
            .trim()

        if (cleaned.equals("null", ignoreCase = true) || cleaned.equals("undefined", ignoreCase = true)) {
            return null
        }

        // Strip greetings like "Hello, Alex" -> "Alex"
        cleaned = GREETING_PREFIX.replace(cleaned, "").trim()

        // Drop obvious multi-line / sentence fragments
        if (cleaned.length < 2 || cleaned.length > 36) return null
        if (cleaned.contains("://") || cleaned.contains("  ")) return null

        val lower = cleaned.lowercase()
        if (lower in GENERIC_LABELS) return null
        if (lower.startsWith("sign in") || lower.startsWith("log in") ||
            lower.startsWith("create account") || lower.startsWith("install steam") ||
            lower.startsWith("get epic") || lower.startsWith("open in")
        ) {
            return null
        }

        return cleaned
    }

    fun decodeJsStringResult(rawJsResult: String?): String? {
        if (rawJsResult.isNullOrBlank() || rawJsResult == "null") return null
        val decoded = runCatching {
            val trimmed = rawJsResult.trim()
            if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
                org.json.JSONTokener(trimmed).nextValue()?.toString()
            } else {
                trimmed
            }
        }.getOrNull()
        return sanitizeDetectedUsername(decoded)
    }

    fun buildUsernameExtractorJs(store: StoreType): String {
        return when (store) {
            StoreType.STEAM -> """
                (function() {
                  try {
                    var el = document.querySelector('#account_pulldown, [data-featuretarget="global-header-user-name"], .user_info .actual_persona_name, .profile_header .actual_persona_name, a.username');
                    if (el) return (el.innerText || el.textContent || '').trim();
                    var globalBtn = document.querySelector('.global_action_link.pulldown');
                    if (globalBtn) return (globalBtn.innerText || globalBtn.textContent || '').trim();
                    return "";
                  } catch (e) { return ""; }
                })();
            """.trimIndent()

            StoreType.EPIC -> """
                (function() {
                  try {
                    function findIn(root) {
                      if (!root) return "";
                      var sels = [
                        '[data-testid="account-name"]',
                        '[data-component="AccountDropdown"] span',
                        '#user .user-name',
                        '.epic-header-account-name',
                        'header [data-testid*="user"] span',
                        'header a[href*="/account/personal"] span',
                        'button[data-testid*="account"] span'
                      ];
                      for (var i = 0; i < sels.length; i++) {
                        var n = root.querySelector(sels[i]);
                        if (n) {
                          var t = (n.innerText || n.textContent || '').trim();
                          if (t.length >= 2 && t.length <= 36) return t;
                        }
                      }
                      var nav = root.querySelector('egs-navigation');
                      if (nav && nav.shadowRoot) {
                        var sr = findIn(nav.shadowRoot);
                        if (sr) return sr;
                      }
                      return "";
                    }
                    return findIn(document);
                  } catch (e) { return ""; }
                })();
            """.trimIndent()

            StoreType.GOG -> """
                (function() {
                  try {
                    var sels = [
                      '[data-cy="account-button-username"]',
                      '.menu-username',
                      '.user-status__username',
                      '.menu-account__user-name',
                      'span.menu-link__label--username'
                    ];
                    for (var i = 0; i < sels.length; i++) {
                      var n = document.querySelector(sels[i]);
                      if (n) {
                        var t = (n.innerText || n.textContent || '').trim();
                        if (t.length >= 2 && t.length <= 36) return t;
                      }
                    }
                    return "";
                  } catch (e) { return ""; }
                })();
            """.trimIndent()

            StoreType.ITCHIO -> """
                (function() {
                  try {
                    var sels = [
                      '.user_panel_widget .user_name',
                      '.user_panel .user_name',
                      '#user_tools .user_name',
                      '.profile_widget .user_name',
                      'header a.user_link'
                    ];
                    for (var i = 0; i < sels.length; i++) {
                      var n = document.querySelector(sels[i]);
                      if (n) {
                        var t = (n.innerText || n.textContent || '').trim();
                        if (t.length >= 2 && t.length <= 36) return t;
                      }
                    }
                    return "";
                  } catch (e) { return ""; }
                })();
            """.trimIndent()

            StoreType.HUMBLE -> """
                (function() {
                  try {
                    var sels = [
                      '[data-testid="account-name"]',
                      '.navbar-account-dropdown .account-name',
                      '.js-account-name',
                      '.user-menu-name',
                      '.account-dropdown-button .label'
                    ];
                    for (var i = 0; i < sels.length; i++) {
                      var n = document.querySelector(sels[i]);
                      if (n) {
                        var t = (n.innerText || n.textContent || '').trim();
                        if (t.length >= 2 && t.length <= 36) return t;
                      }
                    }
                    return "";
                  } catch (e) { return ""; }
                })();
            """.trimIndent()

            StoreType.INDIEGALA -> """
                (function() {
                  try {
                    var sels = [
                      '.profile-private-page-user-nick',
                      '.user-nickname',
                      '.header-user-name',
                      '.profile-user-name',
                      'a[href*="/profile"] .nick'
                    ];
                    for (var i = 0; i < sels.length; i++) {
                      var n = document.querySelector(sels[i]);
                      if (n) {
                        var t = (n.innerText || n.textContent || '').trim();
                        if (t.length >= 2 && t.length <= 36) return t;
                      }
                    }
                    return "";
                  } catch (e) { return ""; }
                })();
            """.trimIndent()

            StoreType.PRIME -> """
                (function() {
                  try {
                    var sels = [
                      '[data-a-target="user-display-name"]',
                      '.account-dropdown__name',
                      '[data-testid="user-name"]',
                      '#nav-link-accountList-nav-line-1'
                    ];
                    for (var i = 0; i < sels.length; i++) {
                      var n = document.querySelector(sels[i]);
                      if (n) {
                        var t = (n.innerText || n.textContent || '').trim();
                        if (t.length >= 2 && t.length <= 36 && !/sign\s*in/i.test(t)) return t;
                      }
                    }
                    return "";
                  } catch (e) { return ""; }
                })();
            """.trimIndent()

            StoreType.OTHER -> ""
        }
    }
}
