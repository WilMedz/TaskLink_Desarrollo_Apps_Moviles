package com.example.tasklink.data.repository

import com.example.tasklink.util.AppRole

internal suspend fun AdminAccountsRepository.loadActiveAccountsByRole(
    role: AppRole
): List<AdminAccount> {
    val accounts = mutableListOf<AdminAccount>()
    var page = 0

    while (true) {
        val result = loadPage(page)
        accounts.addAll(result.accounts.filter { it.role == role && it.active })

        if (page + 1 >= result.totalPages) {
            return accounts.distinctBy { it.uid }
        }

        page++
    }
}