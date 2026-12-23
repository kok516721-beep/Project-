package com.example.dama

enum class PieceColor {
    WHITE, BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
    fun toFirestoreString(): String = if (this == WHITE) "white" else "black"

    companion object {
        fun fromFirestoreString(raw: String?): PieceColor =
            if (raw.equals("black", ignoreCase = true)) BLACK else WHITE
    }
}

enum class PieceType {
    MAN, DAMA
}

data class DamaPiece(
    val color: PieceColor,
    val type: PieceType
) {
    fun toChar(): Char = when (color) {
        PieceColor.WHITE -> if (type == PieceType.DAMA) 'W' else 'w'
        PieceColor.BLACK -> if (type == PieceType.DAMA) 'B' else 'b'
    }

    companion object {
        fun fromChar(ch: Char): DamaPiece? = when (ch) {
            'w' -> DamaPiece(PieceColor.WHITE, PieceType.MAN)
            'W' -> DamaPiece(PieceColor.WHITE, PieceType.DAMA)
            'b' -> DamaPiece(PieceColor.BLACK, PieceType.MAN)
            'B' -> DamaPiece(PieceColor.BLACK, PieceType.DAMA)
            else -> null
        }
    }
}

data class Square(val row: Int, val col: Int) {
    fun isValid(): Boolean = row in 0..7 && col in 0..7
    fun toAlgebraic(): String {
        val file = ('a' + col)
        val rank = 8 - row
        return "$file$rank"
    }
}

data class DamaMove(
    val path: List<Square>, // [start, step1, ..., end]
    val captured: List<Square>, // captured enemy squares in order
    val promotes: Boolean
) {
    val from: Square get() = path.first()
    val to: Square get() = path.last()
    val isCapture: Boolean get() = captured.isNotEmpty()

    fun toNotation(): String {
        val sep = if (isCapture) "x" else "-"
        return path.joinToString(sep) { it.toAlgebraic() }
    }
}

enum class TimeControl(val minutes: Int, val label: String, val tag: String) {
    BULLET_1(1, "၁ မိနစ်", "အမြန်ဆုံး"),
    BLITZ_3(3, "၃ မိနစ်", "အမြန်"),
    RAPID_5(5, "၅ မိနစ်", "သာမန်"),
    CLASSIC_10(10, "၁၀ မိနစ်", "စံနှုန်း"),
    LONG_15(15, "၁၅ မိနစ်", "အချိန်ရှည်");

    fun displayLabel(isEnglish: Boolean): String = if (isEnglish) "$minutes min" else label

    fun displayTag(isEnglish: Boolean): String = if (isEnglish) {
        when (this) {
            BULLET_1 -> "Bullet"
            BLITZ_3 -> "Blitz"
            RAPID_5 -> "Rapid"
            CLASSIC_10 -> "Classic"
            LONG_15 -> "Long"
        }
    } else tag

    companion object {
        fun fromMinutes(min: Int): TimeControl =
            entries.firstOrNull { it.minutes == min } ?: RAPID_5
    }
}

enum class FinishReason(val firestoreValue: String, val displayLabel: String) {
    CAPTURE_ALL("capture_all", "အကွက်အားလုံး စားခံရသည်"),
    NO_MOVES("no_moves", "ရွှေ့စရာအကွက် မရှိတော့ပါ"),
    RESIGNED("resigned", "အရှုံးပေးလိုက်သည်"),
    TIMEOUT("timeout", "အချိန်ကုန်ဆုံးသွားသည်"),
    DRAW_AGREEMENT("draw_agreement", "သရေသဘောတူညီသည်");

    fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) {
        when (this) {
            CAPTURE_ALL -> "All pieces captured"
            NO_MOVES -> "No legal moves left"
            RESIGNED -> "Forfeited / Resigned"
            TIMEOUT -> "Time expired"
            DRAW_AGREEMENT -> "Agreed draw"
        }
    } else displayLabel

    companion object {
        fun fromFirestore(raw: String?): FinishReason =
            entries.firstOrNull { it.firestoreValue == raw } ?: RESIGNED
    }
}
