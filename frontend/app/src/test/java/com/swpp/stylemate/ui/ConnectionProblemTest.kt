// AI-generated with Claude Code (Claude Opus 5.5), 2026-12-01, reviewed by Dongkun Moon
package com.swpp.stylemate.ui

import com.swpp.stylemate.data.recommendation.ErrorMessages
import com.swpp.stylemate.ui.components.isConnectionProblem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Issue #133: which failures get the offline / server-down state instead of their own message. */
class ConnectionProblemTest {
    @Test fun anyFailureWhileOfflineIsAConnectionProblem() {
        assertTrue(isConnectionProblem("옷을 더 등록해 주세요.", online = false))
    }

    @Test fun unreachableServerMessagesAreConnectionProblemsOnline() {
        listOf(ErrorMessages.NETWORK, ErrorMessages.TIMEOUT, ErrorMessages.BUSY, ErrorMessages.UNAVAILABLE,
            ErrorMessages.SERVER, "서버에 연결하지 못했어요. 연결을 확인하고 다시 시도해 주세요.")
            .forEach { assertTrue(it, isConnectionProblem(it, online = true)) }
    }

    @Test fun requestSpecificErrorsKeepTheirOwnMessage() {
        assertFalse(isConnectionProblem("옷장에 상의와 하의가 1벌 이상 필요해요.", online = true))
        assertFalse(isConnectionProblem(null, online = false))
    }
}
