package com.kvrae.hisn.ui.licences

import com.kvrae.hisn.R

/** A licence and its full text, in the folder `licenses` of the assets. */
class Licence(val name: String, val file: String)

private fun mit(file: String) = listOf(Licence("MIT", file))
private fun apache(file: String = "apache_2_0") = listOf(Licence("Apache License 2.0", file))
private fun ofl(file: String) = listOf(Licence("SIL Open Font License 1.1", file))
private val by4 = Licence("CC BY 4.0", "cc_by_4_0")
private val by2 = Licence("CC BY 2.0", "cc_by_2_0")

enum class Kind(val label: Int) {
    MODEL(R.string.credits_models), SITES(R.string.credits_sites),
    FONT(R.string.credits_fonts), SOFTWARE(R.string.credits_software),
}

/**
 * Everything in the app that others made, as in THIRD_PARTY_NOTICES.md: keep both the same. [about] says what
 * it is for and what was changed. Names, addresses and licences are never translated.
 */
enum class Credit(
    val kind: Kind, val title: String, val author: String, val source: String,
    val about: Int, val licences: List<Licence>,
) {
    NSFW(
        Kind.MODEL, "NSFW Detection Model 1.2.0", "Copyright (c) 2020 The nsfw_model Developers",
        "github.com/GantMan/nsfw_model", R.string.credit_nsfw, mit("nsfw_model")
    ),
    SECOND_OPINION(
        Kind.MODEL, "nsfw-image-detection-384", "Marqo", "huggingface.co/Marqo/nsfw-image-detection-384",
        R.string.credit_second_opinion, apache("timm")
    ),
    FACES(
        Kind.MODEL, "YuNet, 2023mar", "Copyright (c) 2020 Shiqi Yu", "huggingface.co/opencv/face_detection_yunet",
        R.string.credit_faces, mit("yunet")
    ),
    BODIES(
        Kind.MODEL, "YOLOX-Nano", "Copyright (c) 2021-2022 Megvii Inc.",
        "huggingface.co/litert-community/yolox-nano-litert", R.string.credit_bodies, apache("yolox")
    ),
    FAIRFACE(
        Kind.MODEL, "FairFace", "Kimmo Kärkkäinen, Jungseock Joo", "github.com/joojs/fairface",
        R.string.credit_fairface, listOf(by4)
    ),
    OPEN_IMAGES(
        Kind.MODEL, "Open Images V7", "Google LLC (boxes and labels)",
        "storage.googleapis.com/openimages/web/index.html", R.string.credit_open_images, listOf(by4, by2)
    ),
    TIMM(
        Kind.MODEL, "mobilenetv3_small_100.lamb_in1k, mobilenetv3_large_100.ra_in1k",
        "timm, Copyright 2019 Ross Wightman", "huggingface.co/timm", R.string.credit_timm, apache("timm")
    ),
    STEVENBLACK(
        Kind.SITES, "StevenBlack/hosts", "Copyright © 2026 Steven Black", "github.com/StevenBlack/hosts",
        R.string.credit_stevenblack, mit("stevenblack_hosts")
    ),
    SINFONIETTA(
        Kind.SITES, "Sinfonietta/hostfiles", "Copyright (c) 2016 Sinfonietta", "github.com/Sinfonietta/hostfiles",
        R.string.credit_list, mit("sinfonietta")
    ),
    // The project's own name isn't one to show to everybody, and its page is closed.
    CLEFSPEARE(
        Kind.SITES, "Clefspeare13", "Clefspeare13, Spirillen", "github.com/StevenBlack/hosts",
        R.string.credit_clefspeare, emptyList()
    ),
    HOSTSVN(
        Kind.SITES, "bigdargon/hostsVN", "Copyright (c) 2026 BigDargon", "github.com/bigdargon/hostsVN",
        R.string.credit_list, mit("hostsvn")
    ),
    TIUXO(
        Kind.SITES, "tiuxo/hosts", "tiuxo", "github.com/tiuxo/hosts", R.string.credit_list, listOf(by4)
    ),
    BRIJRAJ(
        Kind.SITES, "brijrajparmar27/host-sources", "brijrajparmar27",
        "github.com/brijrajparmar27/host-sources", R.string.credit_brijraj, listOf(by4)
    ),
    READEX(
        Kind.FONT, "Readex Pro", "Copyright 2018 The Readex Pro Project Authors",
        "github.com/ThomasJockin/readexpro", R.string.credit_readex, ofl("readex_pro")
    ),
    AMIRI(
        Kind.FONT, "Amiri Quran", "Copyright 2010-2022 The Amiri Quran Project Authors",
        "github.com/aliftype/amiri", R.string.credit_amiri, ofl("amiri_quran")
    ),
    NASTALIQ(
        Kind.FONT, "Noto Nastaliq Urdu", "Copyright 2022 The Noto Project Authors",
        "github.com/notofonts/nastaliq", R.string.credit_nastaliq, ofl("noto_nastaliq")
    ),
    LITERT(
        Kind.SOFTWARE, "LiteRT", "Google", "github.com/google-ai-edge/LiteRT", R.string.credit_litert,
        apache() + Licence("LiteRT, third-party notices", "litert_notices")
    ),
    ANDROIDX(
        Kind.SOFTWARE, "AndroidX, Jetpack Compose", "The Android Open Source Project",
        "developer.android.com/jetpack/androidx", R.string.credit_library, apache()
    ),
    KOTLIN(
        Kind.SOFTWARE, "Kotlin, kotlinx.coroutines, kotlinx.serialization", "JetBrains",
        "github.com/JetBrains/kotlin", R.string.credit_library, apache()
    ),
    HELPERS(
        Kind.SOFTWARE, "Guava, Error Prone annotations, J2ObjC annotations, JSpecify", "Google, JSpecify",
        "github.com/google/guava", R.string.credit_library, apache()
    ),
}
