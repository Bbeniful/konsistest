package com.bbeniful.feturetwo_module

import com.bbeniful.fetureone_module.FakeViewModel
import com.bbeniful.feturetwo_lib.lib.FeatureLibTwo
import com.bbeniful.feturetwo_repository.repository.FeatureTwoRepo

class FakeViewModelTwo(
    private val repo: FeatureTwoRepo
) {

    fun asd(libTwo: FeatureLibTwo) {
        val data = libTwo.boo()
        val fakeViewModel = FakeViewModel()
    }
}