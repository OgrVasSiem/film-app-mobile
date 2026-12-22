package com.example.film_app_mobile.core.models

internal data class FilmPerson(
    val name: String,
    val photoUrl: String?,
    val isDirector: Boolean,
)

internal fun Film.credits(): List<FilmPerson> {
    val directors = director.orEmpty().split(", ").map(String::trim).filter(String::isNotEmpty)
    val cast = actors.map(String::trim).filter(String::isNotEmpty).take(5)
    return buildList {
        directors.forEach { name -> add(FilmPerson(name, personPhotos[name], isDirector = true)) }
        cast.forEach { name -> add(FilmPerson(name, personPhotos[name], isDirector = false)) }
    }.distinctBy { it.name }
}
