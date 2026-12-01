package com.blackholelab.app.render

import android.content.Context
import android.opengl.GLES30
import androidx.annotation.RawRes

/**
 * Compiles and links an OpenGL ES 3.0 vertex + fragment shader pair from res/raw resources.
 */
class ShaderProgram private constructor(
    val programId: Int
) {
    private val uniformCache = HashMap<String, Int>()

    fun use() {
        GLES30.glUseProgram(programId)
    }

    fun getUniformLocation(name: String): Int {
        return uniformCache.getOrPut(name) {
            GLES30.glGetUniformLocation(programId, name)
        }
    }

    fun setFloat(name: String, value: Float) {
        val loc = getUniformLocation(name)
        if (loc >= 0) GLES30.glUniform1f(loc, value)
    }

    fun setInt(name: String, value: Int) {
        val loc = getUniformLocation(name)
        if (loc >= 0) GLES30.glUniform1i(loc, value)
    }

    fun setVec2(name: String, x: Float, y: Float) {
        val loc = getUniformLocation(name)
        if (loc >= 0) GLES30.glUniform2f(loc, x, y)
    }

    fun delete() {
        if (programId != 0) {
            GLES30.glDeleteProgram(programId)
        }
    }

    companion object {
        fun fromRawResources(
            context: Context,
            @RawRes vertexResId: Int,
            @RawRes fragmentResId: Int
        ): ShaderProgram {
            val vertexSource = readRawText(context, vertexResId)
            val fragmentSource = readRawText(context, fragmentResId)
            val vertexShader = compileShader(GLES30.GL_VERTEX_SHADER, vertexSource)
            val fragmentShader = try {
                compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSource)
            } catch (e: RuntimeException) {
                GLES30.glDeleteShader(vertexShader)
                throw e
            }

            val program = GLES30.glCreateProgram()
            if (program == 0) {
                GLES30.glDeleteShader(vertexShader)
                GLES30.glDeleteShader(fragmentShader)
                throw IllegalStateException("Failed to create OpenGL ES 3.0 program.")
            }

            GLES30.glAttachShader(program, vertexShader)
            GLES30.glAttachShader(program, fragmentShader)
            GLES30.glLinkProgram(program)

            val linkStatus = IntArray(1)
            GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, linkStatus, 0)
            GLES30.glDeleteShader(vertexShader)
            GLES30.glDeleteShader(fragmentShader)

            if (linkStatus[0] == 0) {
                val log = GLES30.glGetProgramInfoLog(program)
                GLES30.glDeleteProgram(program)
                throw IllegalStateException("Shader link failed: $log")
            }

            return ShaderProgram(program)
        }

        private fun compileShader(type: Int, source: String): Int {
            val shader = GLES30.glCreateShader(type)
            if (shader == 0) {
                throw IllegalStateException("Failed to create shader object (type=$type).")
            }
            GLES30.glShaderSource(shader, source)
            GLES30.glCompileShader(shader)

            val compiled = IntArray(1)
            GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, compiled, 0)
            if (compiled[0] == 0) {
                val log = GLES30.glGetShaderInfoLog(shader)
                GLES30.glDeleteShader(shader)
                val kind = if (type == GLES30.GL_VERTEX_SHADER) "Vertex" else "Fragment"
                throw IllegalStateException("$kind shader compile failed: $log")
            }
            return shader
        }

        private fun readRawText(context: Context, @RawRes resId: Int): String {
            return context.resources.openRawResource(resId).bufferedReader().use { it.readText() }
        }
    }
}
