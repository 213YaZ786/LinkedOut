package com.linkedout.app.feature.timeline

import com.linkedout.app.core.common.AppError
import com.linkedout.app.core.model.FollowedAccount
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A folder switch keeps the errors of the accounts in the folder it lands on and drops the others'.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineViewModel.kt#errorsIn
 */
class ErrorsInTest {

    private val accounts = listOf(
        FollowedAccount(handle = "Alice", folder = "News"),
        FollowedAccount(handle = "bob", folder = "Sport"),
        FollowedAccount(handle = "carol")
    )

    private val errors = mapOf<String, AppError>(
        "alice" to AppError.Offline,
        "bob" to AppError.DnsFailure("a"),
        "carol" to AppError.Offline
    )

    @Test
    fun `a switch keeps the errors of its folder and drops the others`() {
        assertEquals(setOf("alice"), errorsIn(errors, accounts, "News").keys)
        assertEquals(setOf("bob"), errorsIn(errors, accounts, "Sport").keys)
        assertEquals(setOf("carol"), errorsIn(errors, accounts, FollowedAccount.MAIN).keys)
    }

    @Test
    fun `everything keeps every error`() {
        assertEquals(errors, errorsIn(errors, accounts, null))
    }

    @Test
    fun `a folder without errors shows none`() {
        assertEquals(emptyMap<String, AppError>(), errorsIn(emptyMap(), accounts, "News"))
    }
}
