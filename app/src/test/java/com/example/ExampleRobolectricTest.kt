package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("DuckyScript Studio", appName)
    }

    @Test
    fun `main screen renders and navigates to editor and bluetooth broadcast`() {
        composeRule.onNodeWithTag("home_connect_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_editor").performClick()
        composeRule.onNodeWithTag("code_editor_input").assertIsDisplayed()
        composeRule.onNodeWithTag("validate_code_button").performClick()
        composeRule.onNodeWithTag("nav_devices").performClick()
        composeRule.onNodeWithTag("usb_scan_button").assertIsDisplayed()
        composeRule.onNodeWithTag("devices_bt_tab").performClick()
        composeRule.onNodeWithTag("bt_broadcast_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("bt_broadcast_name_input").assertTextContains("keyboard_28")
        composeRule.onNodeWithTag("topbar_store_button").performClick()
        composeRule.onNodeWithTag("store_publish_button").assertIsDisplayed()
        composeRule.onNodeWithTag("store_random_button").assertIsDisplayed()
        composeRule.onNodeWithTag("store_quick_nick_input").assertIsDisplayed()
        composeRule.onNodeWithTag("store_google_signin_button").assertIsDisplayed()
        composeRule.onNodeWithTag("store_list").performScrollToIndex(2)
        composeRule.onNodeWithTag("store_filter_cmd_scripts").assertIsDisplayed()
        composeRule.onNodeWithTag("store_filter_cmd_scripts").performClick()

        composeRule.onNodeWithTag("topbar_remote_button").performClick()
        composeRule.onNodeWithTag("remote_control_screen").performScrollToIndex(2)
        composeRule.onNodeWithTag("remote_touch_mode_abs").assertIsDisplayed()
        composeRule.onNodeWithTag("remote_touch_mode_rel").assertIsDisplayed()
        composeRule.onNodeWithTag("remote_launch_screen_button").assertIsDisplayed()
        composeRule.onNodeWithTag("remote_agent_code_button").assertIsDisplayed()
        composeRule.onNodeWithTag("remote_fullscreen_button").assertIsDisplayed()
        composeRule.onNodeWithTag("remote_touchpad").assertIsDisplayed()
        composeRule.onNodeWithTag("remote_control_screen").performScrollToIndex(1)
        composeRule.onNodeWithTag("remote_mode_tv").performClick()
        composeRule.onNodeWithTag("remote_control_screen").performScrollToIndex(4)
        composeRule.onNodeWithTag("remote_tv_ok_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_ai").performClick()
        composeRule.onNodeWithTag("ai_target_ducky").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_target_py").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_context_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_debug_current_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_prompt_input").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_send_button").assertIsDisplayed()

        composeRule.onNodeWithTag("topbar_live_type_button").performClick()
        composeRule.onNodeWithTag("live_type_screen").performScrollToIndex(1)
        composeRule.onNodeWithTag("live_type_ru_layout").assertIsDisplayed()
        composeRule.onNodeWithTag("live_type_translit").assertIsDisplayed()
        composeRule.onNodeWithTag("live_type_input").assertIsDisplayed()
        composeRule.onNodeWithTag("live_type_send_button").assertIsDisplayed()

        composeRule.onNodeWithTag("topbar_web_portal_button").performClick()
        composeRule.onNodeWithTag("web_portal_url_text").assertIsDisplayed()
        composeRule.onNodeWithTag("web_portal_toggle_button").assertIsDisplayed()
        composeRule.onNodeWithTag("web_portal_screen").performScrollToIndex(1)
        composeRule.onNodeWithTag("web_portal_screen_share_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("web_portal_canvas_cast_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("web_portal_screen").performScrollToIndex(2)
        composeRule.onNodeWithTag("web_portal_pick_files_btn").assertIsDisplayed()
    }

    @Test
    fun `local web portal serves files and enforces control access approval`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val touches = mutableListOf<Pair<Float, Float>>()
        val server = com.example.device.LocalWebPortalServer(
            context = context,
            onControlTouch = { nx, ny, _ -> touches.add(nx to ny) },
            onControlText = {},
            onControlKey = {}
        )
        server.startServer()
        try {
            val deadline = System.currentTimeMillis() + 3000L
            while (!server.state.value.isRunning && System.currentTimeMillis() < deadline) {
                Thread.sleep(30)
            }
            val port = server.state.value.port
            val base = "http://127.0.0.1:$port"

            // 1. Unapproved touch control must return 403
            val blockedConn = (java.net.URL("$base/api/control/touch").openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                outputStream.write("""{"x":0.5,"y":0.5,"action":"tap"}""".toByteArray())
            }
            assertEquals(403, blockedConn.responseCode)

            // 2. Upload and download file cleanly
            val samplePayload = "REM safe portal file".toByteArray()
            val uploadConn = (java.net.URL("$base/api/upload?name=../../demo.ducky").openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                outputStream.write(samplePayload)
            }
            assertEquals(200, uploadConn.responseCode)
            val uploadedJson = org.json.JSONObject(uploadConn.inputStream.bufferedReader().readText())
            val fileId = uploadedJson.getString("id")

            val dlConn = java.net.URL("$base/api/download?id=$fileId").openConnection() as java.net.HttpURLConnection
            assertEquals(200, dlConn.responseCode)
            assertEquals("REM safe portal file", dlConn.inputStream.bufferedReader().readText())

            // 3. Request control access -> approve -> control succeeds
            val reqConn = (java.net.URL("$base/api/control/request").openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                outputStream.write("""{"deviceName":"TestBrowser"}""".toByteArray())
            }
            assertEquals(200, reqConn.responseCode)
            val reqId = org.json.JSONObject(reqConn.inputStream.bufferedReader().readText()).getString("requestId")
            server.approveControlRequest(reqId)

            val stateConn = java.net.URL("$base/api/state?requestId=$reqId").openConnection() as java.net.HttpURLConnection
            val stateJson = org.json.JSONObject(stateConn.inputStream.bufferedReader().readText())
            val token = stateJson.getString("controlToken")

            val okTouchConn = (java.net.URL("$base/api/control/touch").openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Authorization", "Bearer $token")
                doOutput = true
                outputStream.write("""{"x":0.4,"y":0.6,"action":"tap"}""".toByteArray())
            }
            assertEquals(200, okTouchConn.responseCode)
            assertEquals(1, touches.size)
        } finally {
            server.release()
        }
    }
}
