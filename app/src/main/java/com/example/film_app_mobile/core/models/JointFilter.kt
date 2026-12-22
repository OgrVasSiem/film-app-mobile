package com.example.film_app_mobile.core.models

import kotlinx.serialization.Serializable

@Serializable
data class JointFilter(val type: ContentType, val key: String)
