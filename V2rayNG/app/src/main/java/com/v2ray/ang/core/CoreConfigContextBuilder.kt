package com.v2ray.ang.core

import android.content.Context
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.CoreConfigContext
import com.v2ray.ang.dto.entities.ProfileEntry
import com.v2ray.ang.enums.BalancerStrategyType
import com.v2ray.ang.enums.CoreResolvedType
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.extension.isComplexType
import com.v2ray.ang.extension.isNotNullEmpty
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.Utils

object CoreConfigContextBuilder {

    fun build(context: Context, guid: String): CoreConfigContext? {
        val profile = MmkvManager.decodeServerConfig(guid) ?: return null
        if (profile.configType == EConfigType.CUSTOM) {
            return CoreConfigContext(context = context, guid = guid, isCustom = true)
        }

        val mainEntry = resolveOutbound(AppConfig.TAG_PROXY, ProfileEntry(guid, profile))
        if (mainEntry == null) {
            LogUtil.e(AppConfig.TAG, "Unable to build primary outbound for '${profile.remarks}'")
            return null
        }

        val extraEntries = resolveRoutingOutbounds()
        val combined = listOf(mainEntry) + extraEntries
        val fallbackEntries = resolveFallbackOutbounds(combined)
        val dnsDomains = collectRoutingDomainRulesForDns()
        val dnsRegion = calculateRoutingRegionForDns()

        return CoreConfigContext(
            context = context,
            guid = guid,
            routingRegion = dnsRegion,
            resolvedOutbounds = combined + fallbackEntries,
            routingDomainRules = dnsDomains,
        )
    }

    private fun resolveOutbound(tag: String, entry: ProfileEntry): CoreConfigContext.ResolvedOutbound? {
        val type = entry.profile.configType
        if (type == EConfigType.CUSTOM) return null

        val (targets, kind) = when (type) {
            EConfigType.POLICYGROUP -> resolvePolicyGroupEntries(entry) to CoreResolvedType.POLICYGROUP
            EConfigType.PROXYCHAIN -> {
                val chain = resolveProxyChainEntries(entry)
                val resolvedKind = if (chain.size <= 1) CoreResolvedType.NORMAL else CoreResolvedType.PROXYCHAIN
                chain to resolvedKind
            }
            else -> {
                val groupChain = resolveProxyChainEntriesFromGroup(entry)
                val resolvedKind = if (groupChain.size <= 1) CoreResolvedType.NORMAL else CoreResolvedType.PROXYCHAIN
                groupChain to resolvedKind
            }
        }

        return CoreConfigContext.ResolvedOutbound(
            tag = tag,
            entry = entry,
            resolvedEntries = targets,
            resolvedType = kind,
        )
    }

    private fun resolveRoutingOutbounds(): List<CoreConfigContext.ResolvedOutbound> {
        val items = MmkvManager.decodeRoutingRulesets() ?: return emptyList()
        val output = mutableListOf<CoreConfigContext.ResolvedOutbound>()
        val seenTags = hashSetOf<String>()

        try {
            val candidateTags = items
                .filter { it.enabled }
                .mapNotNull { it.outboundTag.takeIf(String::isNotBlank) }
                .filter { it !in AppConfig.BUILTIN_OUTBOUND_TAGS }
                .distinct()

            for (tag in candidateTags) {
                if (!seenTags.add(tag)) continue
                try {
                    val target = SettingsManager.getProfileEntryViaRemarks(tag)
                    if (target == null) {
                        LogUtil.w(AppConfig.TAG, "Missing profile for routing tag '$tag'")
                        continue
                    }
                    val outbound = resolveOutbound(tag, target)
                    if (outbound == null) {
                        LogUtil.w(AppConfig.TAG, "Custom profile ignored for routing tag '$tag'")
                        continue
                    }
                    if (outbound.resolvedEntries.isEmpty()) {
                        LogUtil.w(AppConfig.TAG, "Empty outbound list for routing tag '$tag'")
                        continue
                    }
                    output.add(outbound)
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "Routing target error for '$tag'", e)
                }
            }
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Could not resolve routing outbounds", e)
        }

        return output
    }

    private fun resolvePolicyGroupEntries(entry: ProfileEntry): List<ProfileEntry> {
        return try {
            val subFilter = entry.profile.policyGroupSubscriptionId
            val pattern = entry.profile.policyGroupFilter
            val compiledRegex = pattern?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { Regex(raw) }.getOrNull()
            }

            MmkvManager.decodeAllServerList()
                .asSequence()
                .mapNotNull { guid -> MmkvManager.decodeServerConfig(guid)?.let { ProfileEntry(guid, it) } }
                .filter { subFilter.isNullOrBlank() || it.profile.subscriptionId == subFilter }
                .filter {
                    if (pattern.isNullOrBlank()) true
                    else compiledRegex?.containsMatchIn(it.profile.remarks) ?: it.profile.remarks.contains(pattern)
                }
                .filter { candidate ->
                    val host = candidate.profile.server
                    host.isNotNullEmpty() && (Utils.isPureIpAddress(host!!) || Utils.isValidUrl(host))
                }
                .filter { !it.profile.configType.isComplexType() }
                .toList()
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Policy group lookup failed for '${entry.profile.remarks}'", e)
            listOf(entry)
        }
    }

    private fun resolveProxyChainEntries(entry: ProfileEntry): List<ProfileEntry> {
        val remarksList = entry.profile.proxyChainProfileList
        if (remarksList.isNullOrEmpty()) return listOf(entry)

        return try {
            remarksList
                .asSequence()
                .mapNotNull { name -> SettingsManager.getProfileEntryViaRemarks(name) }
                .filter { node ->
                    val host = node.profile.server
                    host.isNotNullEmpty() && (Utils.isPureIpAddress(host!!) || Utils.isValidUrl(host))
                }
                .filter { !it.profile.configType.isComplexType() }
                .toList()
                .reversed()
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Chain resolution failed for '${entry.profile.remarks}'", e)
            listOf(entry)
        }
    }

    private fun resolveProxyChainEntriesFromGroup(entry: ProfileEntry): List<ProfileEntry> {
        val subId = entry.profile.subscriptionId
        if (subId.isEmpty()) return listOf(entry)

        return try {
            val subscription = MmkvManager.decodeSubscription(subId) ?: return listOf(entry)
            buildList {
                SettingsManager.getProfileEntryViaRemarks(subscription.nextProfile)?.let(::add)
                add(entry)
                SettingsManager.getProfileEntryViaRemarks(subscription.prevProfile)?.let(::add)
            }
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "Group chain resolution failed for '${entry.profile.remarks}'", e)
            listOf(entry)
        }
    }

    private fun collectRoutingDomainRulesForDns(): List<CoreConfigContext.RoutingDomainRule> {
        val rules = MmkvManager.decodeRoutingRulesets() ?: return emptyList()
        return rules
            .asSequence()
            .filter { it.appliesToAllApps && !it.domain.isNullOrEmpty() }
            .map { rule ->
                val normalizedTag = when (rule.outboundTag) {
                    AppConfig.TAG_DIRECT -> AppConfig.TAG_DIRECT
                    AppConfig.TAG_BLOCKED -> AppConfig.TAG_BLOCKED
                    else -> AppConfig.TAG_PROXY
                }
                CoreConfigContext.RoutingDomainRule(
                    domain = rule.domain.orEmpty(),
                    outboundTag = normalizedTag,
                )
            }
            .toList()
    }

    private fun calculateRoutingRegionForDns(): String? {
        val sharedRules = MmkvManager.decodeRoutingRulesets()
            ?.filter { it.appliesToAllApps }
            ?: return null
        if (sharedRules.size < 2) return null

        val prevRule = sharedRules[sharedRules.lastIndex - 1]
        val finalRule = sharedRules[sharedRules.lastIndex]
        if (prevRule.outboundTag != AppConfig.TAG_DIRECT || finalRule.outboundTag != AppConfig.TAG_DIRECT) {
            return null
        }

        val geoIpRegion = prevRule.ip
            ?.singleOrNull()
            ?.takeIf { it.startsWith("geoip:") }
            ?.substringAfter("geoip:")

        val geoSiteRegion = finalRule.domain
            ?.singleOrNull()
            ?.takeIf { it.startsWith("geosite:") }
            ?.substringAfter("geosite:")
            ?.removePrefix("category-")

        return if (geoIpRegion != null && geoIpRegion == geoSiteRegion) geoIpRegion else null
    }

    private fun resolveFallbackOutbounds(
        current: List<CoreConfigContext.ResolvedOutbound>,
    ): List<CoreConfigContext.ResolvedOutbound> {
        val existingTags = current.mapTo(hashSetOf()) { it.tag }
        return current
            .asSequence()
            .filter { it.resolvedType == CoreResolvedType.POLICYGROUP }
            .filter {
                val strategy = BalancerStrategyType.from(it.entry.profile.policyGroupType)
                strategy.supportsObservatory && it.entry.profile.policyGroupTestOutbounds != false
            }
            .mapNotNull { it.entry.profile.policyGroupFallbackTag }
            .filter { it !in AppConfig.BUILTIN_OUTBOUND_TAGS && it !in existingTags }
            .distinct()
            .mapNotNull { tag ->
                val target = SettingsManager.getProfileEntryViaRemarks(tag) ?: return@mapNotNull null
                if (target.profile.configType == EConfigType.CUSTOM ||
                    target.profile.configType == EConfigType.POLICYGROUP
                ) {
                    null
                } else {
                    resolveOutbound(tag, target)
                }
            }
            .toList()
    }
}
