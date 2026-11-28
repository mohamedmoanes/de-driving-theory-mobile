package com.drivingtheory.model

fun inClass(question: Question, licenseClass: String): Boolean =
    question.part1 || question.licenses.contains(licenseClass)
