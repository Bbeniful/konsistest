package com.bbeniful.fetureone_repository.repository

import com.bbeniful.fetureone_lib.lib.FeatureOneLib

interface FeatureOneRepo {

    fun repoCall(): Int
}


class FeatureOneRepoImpl(
    private val lib: FeatureOneLib
): FeatureOneRepo {
    override fun repoCall(): Int = lib.foo()
}