package com.example.network

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.UnknownHostException

object SafeUrlValidator {

    private val hostRegex = Regex("^[a-zA-Z0-9.-]{1,253}$")
    private val ipv4LiteralRegex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")

    @Volatile
    var allowVpnFakeIp: Boolean = true

    @Volatile
    var vpnTransportActive: Boolean = false

    fun normalizeAndValidateHttpUrl(rawInput: String): Result<HttpUrl> {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("请输入有效的网址"))
        }
        val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
        val url = withScheme.toHttpUrlOrNull()
            ?: return Result.failure(IllegalArgumentException("网址格式无效，仅支持 http / https"))

        if (url.scheme != "http" && url.scheme != "https") {
            return Result.failure(IllegalArgumentException("出于安全限制，仅支持 http 或 https 链接"))
        }
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) {
            return Result.failure(IllegalArgumentException("网址不能包含嵌入式账号密码信息"))
        }
        val host = url.host.lowercase()
        if (host.isBlank() || host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) {
            return Result.failure(IllegalArgumentException("出于安全限制，禁止访问本地或内网地址"))
        }
        if (isLiteralIpHost(host)) {
            val addr = runCatching { InetAddress.getByName(host.trim('[', ']')) }.getOrNull()
            if (addr == null || !isPublicInetAddress(addr)) {
                return Result.failure(IllegalArgumentException("出于安全限制，禁止直接访问内网或保留 IP 地址（$host）"))
            }
        }
        return Result.success(url)
    }

    fun validateSanitizedPingHost(rawHost: String): Result<String> {
        val cleaned = rawHost.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore(":")
            .trim()
            .lowercase()

        if (cleaned.isBlank() || !hostRegex.matches(cleaned) || cleaned.startsWith(".") || cleaned.endsWith(".")) {
            return Result.failure(IllegalArgumentException("请输入合法的域名或公网 IPv4 地址"))
        }
        if (cleaned == "localhost" || cleaned.endsWith(".local") || cleaned.endsWith(".internal")) {
            return Result.failure(IllegalArgumentException("出于安全限制，禁止探测本地或内网地址"))
        }
        if (isLiteralIpHost(cleaned)) {
            val addr = runCatching { InetAddress.getByName(cleaned) }.getOrNull()
            if (addr == null || !isPublicInetAddress(addr)) {
                return Result.failure(IllegalArgumentException("出于安全限制，禁止探测内网或保留 IP 地址（$cleaned）"))
            }
        }
        return Result.success(cleaned)
    }

    fun resolvePublicAddresses(host: String): Result<List<InetAddress>> {
        val normalizedHost = host.trim().lowercase()
        if (normalizedHost == "localhost" || normalizedHost.endsWith(".local") || normalizedHost.endsWith(".internal")) {
            return Result.failure(IllegalArgumentException("出于安全限制，禁止访问本地或内网地址"))
        }
        val addresses = try {
            InetAddress.getAllByName(normalizedHost).toList()
        } catch (e: UnknownHostException) {
            return Result.failure(IllegalArgumentException("域名解析失败：$normalizedHost"))
        }
        if (addresses.isEmpty()) {
            return Result.failure(IllegalArgumentException("未解析到有效网络地址：$normalizedHost"))
        }
        return validateResolvedAddresses(
            host = normalizedHost,
            addresses = addresses,
            allowFakeIpForDomain = allowVpnFakeIp || vpnTransportActive
        )
    }

    internal fun validateResolvedAddresses(
        host: String,
        addresses: List<InetAddress>,
        allowFakeIpForDomain: Boolean
    ): Result<List<InetAddress>> {
        val isLiteral = isLiteralIpHost(host)
        val blocked = addresses.firstOrNull { addr ->
            when {
                isPublicInetAddress(addr) -> false
                !isLiteral && allowFakeIpForDomain && isLikelyVpnFakeIp(addr) -> false
                else -> true
            }
        }
        if (blocked != null) {
            return Result.failure(
                IllegalArgumentException(
                    "已拦截内网或保留 IP 地址（${blocked.hostAddress}）。若您开启了 VPN / 代理 Fake-IP 模式，请在「我的 → 兼容 VPN / Fake-IP」中确认已启用"
                )
            )
        }
        return Result.success(addresses)
    }

    fun isLiteralIpHost(host: String): Boolean {
        val trimmed = host.trim().trim('[', ']')
        if (trimmed.isEmpty()) return false
        if (':' in trimmed) return true
        return ipv4LiteralRegex.matches(trimmed)
    }

    /**
     * Fake-IP pools commonly returned by local TUN/VPN DNS resolvers (Clash / Sing-box / Surge / V2Ray)
     * when resolving valid public domain names:
     * - 127.0.0.0/8 excluding exact loopback 127.0.0.1
     * - 198.18.0.0/15 (RFC 2544 benchmarking range reused by TUN fake-ip DNS)
     */
    fun isLikelyVpnFakeIp(address: InetAddress): Boolean {
        if (address !is Inet4Address) return false
        val b = address.address
        val b0 = b[0].toInt() and 0xFF
        val b1 = b[1].toInt() and 0xFF
        val b2 = b[2].toInt() and 0xFF
        val b3 = b[3].toInt() and 0xFF
        if (b0 == 127) {
            return !(b1 == 0 && b2 == 0 && b3 == 1)
        }
        return b0 == 198 && (b1 == 18 || b1 == 19)
    }

    fun isPublicInetAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return false
        }

        return when (address) {
            is Inet4Address -> {
                val b = address.address
                val b0 = b[0].toInt() and 0xFF
                val b1 = b[1].toInt() and 0xFF
                when {
                    b0 == 0 -> false // 0.0.0.0/8
                    b0 == 10 -> false // 10.0.0.0/8
                    b0 == 100 && b1 in 64..127 -> false // 100.64.0.0/10 CGNAT
                    b0 == 127 -> false // 127.0.0.0/8
                    b0 == 169 && b1 == 254 -> false // 169.254.0.0/16 link-local / metadata
                    b0 == 172 && b1 in 16..31 -> false // 172.16.0.0/12
                    b0 == 192 && b1 == 0 && (b[2].toInt() and 0xFF) == 0 -> false // 192.0.0.0/24
                    b0 == 192 && b1 == 168 -> false // 192.168.0.0/16
                    b0 == 198 && (b1 == 18 || b1 == 19) -> false // 198.18.0.0/15 benchmark
                    b0 >= 224 -> false // multicast & reserved
                    else -> true
                }
            }
            is Inet6Address -> {
                val bytes = address.address
                val firstByte = bytes[0].toInt() and 0xFF
                // fc00::/7 Unique Local Address (ULA)
                if ((firstByte and 0xFE) == 0xFC) return false
                // ::1 loopback, :: unspecified handled above; check IPv4-mapped ::ffff:a.b.c.d
                val isV4Mapped = (0..9).all { bytes[it].toInt() == 0 } &&
                    (bytes[10].toInt() and 0xFF) == 0xFF &&
                    (bytes[11].toInt() and 0xFF) == 0xFF
                if (isV4Mapped) {
                    val v4 = InetAddress.getByAddress(bytes.copyOfRange(12, 16))
                    return isPublicInetAddress(v4)
                }
                true
            }
            else -> false
        }
    }
}

