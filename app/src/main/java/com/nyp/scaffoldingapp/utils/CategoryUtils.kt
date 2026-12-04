package com.nyp.scaffoldingapp.utils

import com.nyp.scaffoldingapp.data.users.UserCategory

fun getStudyCategories(): List<String> {
    return UserCategory.entries
        .filter { it != UserCategory.TYPE_SCHOOL }
        .map { it.studyCategory }
}