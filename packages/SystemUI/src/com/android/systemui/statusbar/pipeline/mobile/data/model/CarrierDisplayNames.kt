/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.systemui.statusbar.pipeline.mobile.data.model

import android.content.Context
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import com.android.systemui.res.R

/**
 * Single source of truth for the name shown to identify a subscription.
 *
 * Every surface that displays a SIM name (status bar operator name, shade carrier labels, keyguard
 * carrier text and the accessibility descriptions of the mobile icons) goes through here, so that
 * the same subscription always renders the same string.
 *
 * Priority, highest first:
 *  1. the name the user typed in Settings, i.e. [SubscriptionManager.NAME_SOURCE_USER_INPUT]. A
 *     network-wide mapping must never override it.
 *  2. the canonical name of the home carrier, looked up by MCC/MNC and localized through
 *     resources, so `CMCC`, `CHINA MOBILE` and `China Mobile` all end up as one string.
 *  3. the display name provided by the platform (carrier app, SPN, PNN or PLMN, in that order).
 *  4. the plain carrier name, used only when the display name is empty.
 */
object CarrierDisplayNames {

    /** Resolves the name for a subscription already mapped to [SubscriptionModel]. */
    @JvmStatic
    fun resolveName(context: Context, model: SubscriptionModel): String {
        if (model.isUserDefinedName) {
            return model.displayName
        }
        return canonicalName(context, model.mccMnc)
            ?: model.displayName.ifEmpty { model.carrierName }
    }

    /** Resolves the name directly from a [SubscriptionInfo]. */
    @JvmStatic
    fun resolveName(context: Context, info: SubscriptionInfo): String {
        if (info.displayNameSource == SubscriptionManager.NAME_SOURCE_USER_INPUT) {
            return info.displayName?.toString().orEmpty()
        }
        return canonicalName(context, plmnOf(info))
            ?: info.displayName?.toString()?.takeIf { it.isNotEmpty() }
            ?: info.carrierName?.toString().orEmpty()
    }

    /** Builds the `MCC` + `MNC` key used by [canonicalName], e.g. `46001`. */
    @JvmStatic
    fun plmnOf(info: SubscriptionInfo): String =
        info.mccString.orEmpty() + info.mncString.orEmpty()

    /**
     * Canonical name of the home carrier for [mccMnc], or null when the mapping does not know the
     * network. Only well-known carriers are listed: a wrong guess is worse than the name reported
     * by the network itself, so unknown MCC/MNC pairs deliberately fall through to the platform
     * name in [resolveName].
     */
    private fun canonicalName(context: Context, mccMnc: String): String? {
        val resId =
            when (mccMnc) {
                // China Mobile, including the 46004/46007/46008 networks it inherits
                "46000",
                "46002",
                "46004",
                "46007",
                "46008" -> R.string.carrier_display_name_china_mobile
                // China Unicom
                "46001",
                "46006",
                "46009" -> R.string.carrier_display_name_china_unicom
                // China Telecom, including the legacy CDMA network 46005
                "46003",
                "46005",
                "46011" -> R.string.carrier_display_name_china_telecom
                // China Broadnet (中国广电), the 700 MHz operator that started in 2022
                "46015" -> R.string.carrier_display_name_china_broadnet
                else -> return null
            }
        return context.getString(resId)
    }
}
