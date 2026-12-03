package com.yizhizuo.app

import android.os.Bundle
import android.text.Html
import android.widget.ImageButton
import android.widget.TextView

/** 隐私政策静态页（对齐 H5 view-privacy 的三语章节正文）。 */
class PolicyActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_policy)

        findViewById<ImageButton>(R.id.btn_back).setOnClickListener { finish() }

        val body = findViewById<TextView>(R.id.policy_body)
        val html = when (LangPrefs.current) {
            LangPrefs.KEY_EN -> EN_HTML
            LangPrefs.KEY_ZH_TW -> ZH_TW_HTML
            else -> ZH_HTML
        }
        @Suppress("DEPRECATION")
        body.text = Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY)
    }

    companion object {
        private const val ZH_HTML = """
            <p>本政策说明 PEW（以下简称“本应用”）在使用过程中对信息的处理方式。本应用是一款本地待办与记录工具，我们尽量减少对个人信息的收集。</p>
            <h2>我们收集和存储的信息</h2>
            <ul>
            <li>本应用不要求注册账号，不收集姓名、手机号、身份证号等身份信息。</li>
            <li>你手动录入的待办、笔记、工作记录、备注及分类等内容，仅保存在当前设备的本地存储（localStorage）中，默认不上传服务器。</li>
            <li>本应用不主动读取设备的通讯录、相册、文件、位置、麦克风或设备标识符。</li>
            </ul>
            <h2>申请的系统权限</h2>
            <ul>
            <li>网络访问权限：用于加载应用页面所需内容。</li>
            <li>未申请定位、相机、相册/存储读取、通讯录、麦克风、传感器、推送通知等敏感权限。</li>
            </ul>
            <h2>第三方服务与外链</h2>
            <ul>
            <li>在你同意隐私政策后，应用会通过 Supabase 收集匿名设备与版本信息：设备系统、浏览器、屏幕分辨率、系统语言、应用版本；不记录页面访问与条目数量，也不含任何待办或笔记文字，不关联身份信息。可在设置中随时关闭匿名统计。</li>
            <li>赞助页面可能包含 PayPal、Ko-fi 等外部链接，跳转后由对应第三方页面及其隐私政策约束。</li>
            </ul>
            <h2>数据备份、导出与删除</h2>
            <ul>
            <li>可通过“数据备份”将全部本地记录导出为 JSON 文件自行留存，也可从备份文件导入恢复。</li>
            <li>删除记录先进入回收站，可恢复或彻底删除；卸载应用将清除设备上保存的本地数据。</li>
            </ul>
            <h2>未成年人保护</h2>
            <ul>
            <li>本应用不含社交、私信或公开发布功能；未成年人应在监护人指导下使用。</li>
            </ul>
            <p>联络邮箱：【待填写】</p>
        """

        private const val ZH_TW_HTML = """
            <p>本政策說明 PEW（以下簡稱「本應用」）在使用過程中對資訊的處理方式。本應用是一款本地待辦與記錄工具，我們盡量減少對個人資訊的收集。</p>
            <h2>我們收集和儲存的資訊</h2>
            <ul>
            <li>本應用不要求註冊帳號，不收集姓名、手機號碼、身分證字號等身分資訊。</li>
            <li>你手動輸入的待辦、筆記、工作記錄、備註及分類等內容，僅儲存在目前裝置的本機儲存（localStorage）中，預設不上傳伺服器。</li>
            <li>本應用不主動讀取裝置的通訊錄、相片、檔案、位置、麥克風或裝置識別碼。</li>
            </ul>
            <h2>申請的系統權限</h2>
            <ul>
            <li>網路存取權限：用於載入應用頁面所需內容。</li>
            <li>未申請定位、相機、相片/儲存讀取、通訊錄、麥克風、感測器、推送通知等敏感權限。</li>
            </ul>
            <h2>第三方服務與外部連結</h2>
            <ul>
            <li>在你同意隱私政策後，應用會透過 Supabase 收集匿名裝置與版本資訊：裝置系統、瀏覽器、螢幕解析度、系統語言、應用版本；不記錄頁面存取與項目數量，也不含任何待辦或筆記文字，不關聯身分資訊。可在設定中隨時關閉匿名統計。</li>
            <li>贊助頁面可能包含 PayPal、Ko-fi 等外部連結，跳轉後由對應第三方頁面及其隱私政策約束。</li>
            </ul>
            <h2>資料備份、匯出與刪除</h2>
            <ul>
            <li>可透過「資料備份」將全部本機記錄匯出為 JSON 檔案自行留存，也可從備份檔案匯入還原。</li>
            <li>刪除記錄先進入回收筒，可還原或永久刪除；解除安裝應用將清除裝置上儲存的本機資料。</li>
            </ul>
            <h2>未成年人保護</h2>
            <ul>
            <li>本應用不含社交、私信或公開發布功能；未成年人應在監護人指導下使用。</li>
            </ul>
            <p>聯絡信箱：【待填寫】</p>
        """

        private const val EN_HTML = """
            <p>This policy explains how PEW (the “App”) handles information. The App is a local todo and notes tool designed to collect as little personal information as possible.</p>
            <h2>Information we collect and store</h2>
            <ul>
            <li>The App does not require an account and does not collect identity details such as your name, phone number, or ID number.</li>
            <li>Todos, notes, work records, remarks, and categories you enter are stored only in your device’s local storage (localStorage) and are not uploaded to a server by default.</li>
            <li>The App does not actively read your contacts, photos, files, location, microphone, or device identifiers.</li>
            </ul>
            <h2>System permissions</h2>
            <ul>
            <li>Network access: used to load the app’s page content.</li>
            <li>No location, camera, photos/storage, contacts, microphone, sensors, or push notification permissions are requested.</li>
            </ul>
            <h2>Third-party services and links</h2>
            <ul>
            <li>After you agree, the App sends anonymous device and version info to Supabase: OS, browser, screen resolution, system language, and app version. No page visits or item counts are recorded, no todo or note text is collected, and nothing is tied to your identity. You can turn this off anytime in Settings.</li>
            <li>The sponsor page may include external links to PayPal, Ko-fi, or similar services; after tapping through, that third party’s own privacy policy applies.</li>
            </ul>
            <h2>Backup, export, and deletion</h2>
            <ul>
            <li>You can export all local records as a JSON backup file or restore from one.</li>
            <li>Deleted records go to the trash first and can be restored or permanently removed; uninstalling the App clears the local data on your device.</li>
            </ul>
            <h2>Minors</h2>
            <ul>
            <li>The App has no social, messaging, or public posting features; minors should use it under guardian supervision.</li>
            </ul>
            <p>Contact email: [to be provided]</p>
        """
    }
}
