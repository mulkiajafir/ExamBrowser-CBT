// Logo sekolah MTs Yaspi Al-Falah Cibeber di bagian atas lobby
    val logoView = ImageView(this).apply {
        setImageResource(R.drawable.mts)
        scaleType = ImageView.ScaleType.FIT_CENTER
        adjustViewBounds = true
        val size = (130 * density).toInt()
        layoutParams = LinearLayout.LayoutParams(size, size).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setMargins(0, 0, 0, (16 * density).toInt())
        }
    }
