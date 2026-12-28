package com.liasse.mobile.model.repository.cover

import com.liasse.mobile.model.cover.AiQuota
import com.liasse.mobile.model.cover.CoverRecognition
import com.liasse.mobile.model.cover.CoverText
import com.liasse.mobile.model.isbn.IsbnBook
import java.io.File

interface ICoverBookRepository {
    suspend fun getQuota(): AiQuota?

    suspend fun recognizeCover(photo: File): CoverRecognition

    suspend fun findEditions(cover: CoverText): Result<List<IsbnBook>>
}
