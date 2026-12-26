package com.hiaashuu.yootube

class NavAutoHide(private val hideAfter: Float, private val showAfter: Float) {
    var hidden = false
        private set
    private var down = 0f
    private var up = 0f

    fun onScroll(deltaY: Float): Boolean {
        if (deltaY < 0f) {
            down += -deltaY
            up = 0f
            if (!hidden && down >= hideAfter) {
                hidden = true
                down = 0f
            }
        } else if (deltaY > 0f) {
            up += deltaY
            down = 0f
            if (hidden && up >= showAfter) {
                hidden = false
                up = 0f
            }
        }
        return hidden
    }

    fun reset() {
        hidden = false
        down = 0f
        up = 0f
    }
}
