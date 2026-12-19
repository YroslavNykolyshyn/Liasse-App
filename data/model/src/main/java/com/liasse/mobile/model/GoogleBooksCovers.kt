package com.liasse.mobile.model

import com.liasse.mobile.api.apimodels.GoogleImageLinks

internal fun GoogleImageLinks?.toCoverUrl(): String? =
    (this?.thumbnail ?: this?.smallThumbnail)
        ?.replaceFirst("http://", "https://")
        ?.replace("&edge=curl", "")
