package com.liasse.mobile.guide

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

@Composable
fun GuideRouter(viewModel: GuideViewModel = hiltViewModel()) {
    GuideScreen(onAction = viewModel::onAction)
}
