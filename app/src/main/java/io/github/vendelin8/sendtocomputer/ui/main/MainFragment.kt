/*
 *     This file is part of Send To Computer  Copyright (C) 2019  Jimmy <https://github.com/jimmod/ShareToComputer>.
 *     Copyright (C) 2026 Gergely Bódi (vendelin8)
 *     Modified by Gergely Bódi (vendelin8) on 2026-12-22 for Send To Computer.
 *
 *     Send To Computer is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Send To Computer is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with Send To Computer.  If not, see <https://www.gnu.org/licenses/>.
 *
 */

package io.github.vendelin8.sendtocomputer.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import io.github.vendelin8.sendtocomputer.ShareRequest
import io.github.vendelin8.sendtocomputer.databinding.FragmentMainBinding
import io.github.vendelin8.sendtocomputer.logging.MyLog
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainFragment : Fragment() {

    private val mainViewModel: MainViewModel by viewModel()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        MyLog.i("onCreateView")
        val binding = FragmentMainBinding.inflate(inflater, container, false)

        val sectionsPagerAdapter =
            SectionsPagerAdapter(activity!!, childFragmentManager)
        binding.viewPager.adapter = sectionsPagerAdapter
        binding.tabs.setupWithViewPager(binding.viewPager)

        (arguments?.get(ARGS_REQUEST) as ShareRequest?)?.let {
            mainViewModel.setRequest(it)
        }

        (arguments?.getInt(ARGS_VIEW_TAB, -1))?.let {
            if (it != -1) {
                binding.viewPager.currentItem = it
            }
        }

        return binding.root
    }

    override fun onDestroyView() {
        MyLog.i("onDestroyView")
        super.onDestroyView()
    }

    companion object {
        private const val ARGS_REQUEST = "request"
        private const val ARGS_VIEW_TAB = "viewTabPos"

        fun createBundle(request: ShareRequest): Bundle {
            return Bundle().apply {
                putParcelable(ARGS_REQUEST, request)
            }
        }

        fun createViewTabBundle(position: Int): Bundle {
            return Bundle().apply {
                putInt(ARGS_VIEW_TAB, position)
            }
        }
    }
}
