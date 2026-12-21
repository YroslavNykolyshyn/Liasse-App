package com.liasse.mobile.api.cloud.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteErrorKindTest {
    @Test
    fun `data and constraint errors reject the row`() {
        listOf("22001", "22P02", "23502", "23503", "23505", "23514").forEach {
            assertEquals(it, RemoteErrorKind.RowRejected, postgrestErrorKind(it, 400))
        }
        assertEquals(RemoteErrorKind.RowRejected, postgrestErrorKind("23505", 409))
    }

    @Test
    fun `auth and permission errors are not allowed`() {
        assertEquals(RemoteErrorKind.NotAllowed, postgrestErrorKind("42501", 403))
        assertEquals(RemoteErrorKind.NotAllowed, postgrestErrorKind("42501", 400))
        assertEquals(RemoteErrorKind.NotAllowed, postgrestErrorKind("PGRST301", 401))
        assertEquals(RemoteErrorKind.NotAllowed, postgrestErrorKind("PGRST303", 400))
        assertEquals(RemoteErrorKind.NotAllowed, postgrestErrorKind(null, 401))
        assertEquals(RemoteErrorKind.NotAllowed, postgrestErrorKind("23505", 403))
    }

    @Test
    fun `other errors are temporary`() {
        assertEquals(RemoteErrorKind.Temporary, postgrestErrorKind(null, 500))
        assertEquals(RemoteErrorKind.Temporary, postgrestErrorKind("57014", 500))
        assertEquals(RemoteErrorKind.Temporary, postgrestErrorKind("PGRST000", 503))
        assertEquals(RemoteErrorKind.Temporary, postgrestErrorKind("42P01", 404))
    }

    @Test
    fun `storage errors are sorted by status`() {
        assertEquals(RemoteErrorKind.RowRejected, storageErrorKind(413))
        assertEquals(RemoteErrorKind.RowRejected, storageErrorKind(404))
        assertEquals(RemoteErrorKind.NotAllowed, storageErrorKind(401))
        assertEquals(RemoteErrorKind.NotAllowed, storageErrorKind(403))
        assertEquals(RemoteErrorKind.Temporary, storageErrorKind(500))
        assertEquals(RemoteErrorKind.Temporary, storageErrorKind(503))
    }
}
