package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.IPAPIInfo
import com.v2ray.ang.dto.UrlContentRequest
import com.v2ray.ang.util.HttpUtil
import com.v2ray.ang.util.JsonUtil
import com.v2ray.ang.util.LogUtil
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.UnknownHostException

object SpeedtestManager {

    private const val MAX_IPV4_CANDIDATES = 2
    private const val MAX_IPV6_CANDIDATES = 1
    private const val TCP_SAMPLES = 2

    data class RemoteEndpointInfo(
        val country: String?,
        val ipAddress: String?,
    )

    /**
     * Measures the time taken to establish a TCP connection to a given URL and port.
     * Resolves DNS before timing, prefers IPv4 with IPv6 fallback, and takes the best RTT sample.
     *
     * @param url The host or IP address to connect to.
     * @param port The port to connect to.
     * @param timeoutMs Per-attempt socket connect timeout in milliseconds.
     * @return The connection time in milliseconds, or -1 if the connection failed.
     */
    fun socketConnectTime(url: String, port: Int, timeoutMs: Int = 1500): Long {
        if (url.isBlank() || port !in 1..65535) return -1L

        val candidates = try {
            val all = InetAddress.getAllByName(url)
            val ipv4 = all.filterIsInstance<Inet4Address>()
                .distinctBy { it.hostAddress }
                .take(MAX_IPV4_CANDIDATES)
            val ipv6 = all.filterIsInstance<Inet6Address>()
                .distinctBy { it.hostAddress }
                .take(MAX_IPV6_CANDIDATES)
            ipv4 + ipv6
        } catch (e: UnknownHostException) {
            LogUtil.e(AppConfig.TAG, "Unknown host: $url", e)
            return -1L
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to resolve host: $url", e)
            return -1L
        }

        if (candidates.isEmpty()) return -1L

        for (address in candidates) {
            val firstRtt = measureSingleTcpConnect(address, port, timeoutMs) ?: continue
            var bestRtt = firstRtt
            repeat(TCP_SAMPLES - 1) {
                val sample = measureSingleTcpConnect(address, port, timeoutMs)
                if (sample != null && sample < bestRtt) {
                    bestRtt = sample
                }
            }
            return bestRtt
        }

        return -1L
    }

    private fun measureSingleTcpConnect(address: InetAddress, port: Int, timeoutMs: Int): Long? {
        var socket: Socket? = null
        return try {
            socket = Socket().apply {
                tcpNoDelay = true
                soTimeout = timeoutMs
            }
            val startNanos = System.nanoTime()
            socket.connect(InetSocketAddress(address, port), timeoutMs)
            val elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L
            elapsedMs.coerceAtLeast(1L)
        } catch (e: IOException) {
            LogUtil.e(AppConfig.TAG, "socketConnectTime IOException: ${e.message}")
            null
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Failed to establish socket connection to port $port", e)
            null
        } finally {
            socket?.let { s ->
                try {
                    if (!s.isClosed) {
                        s.close()
                    }
                } catch (_: IOException) {
                }
            }
        }
    }

    fun getRemoteIPInfo(): RemoteEndpointInfo? {
        val url = MmkvManager.decodeSettingsString(AppConfig.PREF_IP_API_URL)
            .takeIf { !it.isNullOrBlank() } ?: AppConfig.IP_API_URL

        val proxyUsername = SettingsManager.getSocksUsername()
        val proxyPassword = SettingsManager.getSocksPassword()
        val httpPort = SettingsManager.getHttpPort()
        if (httpPort == 0) return null
        val content = HttpUtil.getUrlContent(
            UrlContentRequest(
                url = url,
                timeout = 5000,
                httpPort = httpPort,
                proxyUsername = proxyUsername,
                proxyPassword = proxyPassword
            )
        ) ?: return null
        val ipInfo = JsonUtil.fromJsonSafe(content, IPAPIInfo::class.java) ?: return null

        val ip = listOf(
            ipInfo.ip,
            ipInfo.clientIp,
            ipInfo.ip_addr,
            ipInfo.query
        ).firstOrNull { !it.isNullOrBlank() }

        val country = listOf(
            ipInfo.country_code,
            ipInfo.country,
            ipInfo.countryCode,
            ipInfo.location?.country_code
        ).firstOrNull { !it.isNullOrBlank() }

        return RemoteEndpointInfo(
            country = country,
            ipAddress = ip,
        )
    }
}
