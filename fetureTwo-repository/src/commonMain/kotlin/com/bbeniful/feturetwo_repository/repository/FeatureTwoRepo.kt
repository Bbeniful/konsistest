package com.bbeniful.feturetwo_repository.repository

import com.bbeniful.feturetwo_lib.lib.FeatureLibTwo

interface FeatureTwoRepo {

    fun boo(): String
}


class FeatureTwoRepoImpl(
    private val lib: FeatureLibTwo
): FeatureTwoRepo {

    override fun boo(): String {
        TODO("Not yet implemented")
    }
}