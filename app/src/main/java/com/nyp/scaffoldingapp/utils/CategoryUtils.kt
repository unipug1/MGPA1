package com.nyp.scaffoldingapp.utils

import com.nyp.scaffoldingapp.data.users.UserCategory

fun getStudyCategory(category: UserCategory): String {
    return when (category) {
        UserCategory.POLYTECHNIC -> "Poly & ITE"

        UserCategory.SECONDARY_SCHOOL -> "Secondary"

        else -> category.categoryName
    }
}