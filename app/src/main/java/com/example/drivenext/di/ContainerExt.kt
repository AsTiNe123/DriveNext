package com.example.drivenext.di

import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.drivenext.DriveNextApp

val AppCompatActivity.appContainer: AppContainer
    get() = (application as DriveNextApp).container

val Fragment.appContainer: AppContainer
    get() = (requireActivity().application as DriveNextApp).container
