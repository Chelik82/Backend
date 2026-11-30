package ru.nto.team

class ValidationException(val errors: Map<String, String>) : RuntimeException()
