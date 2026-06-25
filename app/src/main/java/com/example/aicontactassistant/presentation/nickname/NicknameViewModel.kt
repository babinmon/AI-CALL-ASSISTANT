package com.example.aicontactassistant.presentation.nickname

import androidx.lifecycle.ViewModel
import com.example.aicontactassistant.data.repository.NicknameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class NicknameViewModel @Inject constructor(
    val repository: NicknameRepository
) : ViewModel()
