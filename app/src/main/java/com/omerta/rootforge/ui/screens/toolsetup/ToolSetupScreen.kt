package com.omerta.rootforge.ui.screens.toolsetup

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Base64
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.omerta.rootforge.core.TermuxBridgeManager
import com.omerta.rootforge.ui.components.ConsolePanel
import com.omerta.rootforge.ui.components.OmertaScaffold
import kotlinx.coroutines.launch

private object ToolPayloads {
    const val CONFIGURE = "c2V0ICtlCmVjaG8gIj09PSBST09URk9SR0UgVEVSTVVYIEJSSURHRSBDT05GSUcgPT09Igpta2RpciAtcCAiJEhPTUUvLnRlcm11eCIgIiRIT01FL29tZXJ0YV9icmlkZ2UiClBST1A9IiRIT01FLy50ZXJtdXgvdGVybXV4LnByb3BlcnRpZXMiCnRvdWNoICIkUFJPUCIKVE1QPSIkUFJPUC50bXAuJCQiCmF3ayAnCiAgJDAgfiAvXltbOnNwYWNlOl1dKmFsbG93LWV4dGVybmFsLWFwcHNbWzpzcGFjZTpdXSo9LyB7IG5leHQgfQogIHsgcHJpbnQgfQogIEVORCB7IHByaW50ICIiOyBwcmludCAiYWxsb3ctZXh0ZXJuYWwtYXBwcyA9IHRydWUiIH0KJyAiJFBST1AiID4gIiRUTVAiICYmIG12ICIkVE1QIiAiJFBST1AiCnRlcm11eC1yZWxvYWQtc2V0dGluZ3MgPi9kZXYvbnVsbCAyPiYxIHx8IHRydWUKCmNhdCA+ICIkSE9NRS9vbWVydGFfYnJpZGdlL2JyaWRnZS10ZXN0LnNoIiA8PCdFT0YnCiMhL2RhdGEvZGF0YS9jb20udGVybXV4L2ZpbGVzL3Vzci9iaW4vYmFzaAplY2hvICI9PT0gUk9PVEZPUkdFIFRFUk1VWCBCUklER0UgVEVTVCA9PT0iCmVjaG8gIkRhdGU6ICQoZGF0ZSkiCmVjaG8gIlVzZXI6ICQod2hvYW1pKSIKZWNobyAiSE9NRTogJEhPTUUiCmVjaG8gIlBSRUZJWDogJFBSRUZJWCIKZWNobwpncmVwIC1FICdeW1s6c3BhY2U6XV0qYWxsb3ctZXh0ZXJuYWwtYXBwcycgIiRIT01FLy50ZXJtdXgvdGVybXV4LnByb3BlcnRpZXMiIDI+L2Rldi9udWxsIHx8IHRydWUKZWNobwpmb3IgeCBpbiBiYXNoIGFkYiBmYXN0Ym9vdCBweXRob24gZ2l0IHRlcm11eC1pbmZvIHRlcm11eC11c2I7IGRvCiAgcHJpbnRmICIlLTE4cyA6ICIgIiR4IgogIGNvbW1hbmQgLXYgIiR4IiAyPi9kZXYvbnVsbCB8fCBlY2hvIE1JU1NJTkcKZG9uZQpFT0YKY2htb2QgNzAwICIkSE9NRS9vbWVydGFfYnJpZGdlL2JyaWRnZS10ZXN0LnNoIgoKZWNobwplY2hvICJDb25maWd1cmVkOiIKZ3JlcCAtRSAnXltbOnNwYWNlOl1dKmFsbG93LWV4dGVybmFsLWFwcHMnICIkUFJPUCIgMj4vZGV2L251bGwgfHwgdHJ1ZQplY2hvCmVjaG8gIkJyaWRnZSBoZWxwZXI6ICRIT01FL29tZXJ0YV9icmlkZ2UvYnJpZGdlLXRlc3Quc2giCmVjaG8gIk5PVEU6IEFuZHJvaWQgbWF5IHN0aWxsIHJlcXVpcmUgUlVOX0NPTU1BTkQgcGVybWlzc2lvbiB0byBiZSBncmFudGVkIHRvIFJPT1RGT1JHRS4iCg=="
    const val CORE = "c2V0ICtlCmVjaG8gIj09PSBST09URk9SR0UgQ09SRSAvIEFORFJPSUQgVE9PTCBJTlNUQUxMID09PSIKZXhwb3J0IERFQklBTl9GUk9OVEVORD1ub25pbnRlcmFjdGl2ZQpwa2cgdXBkYXRlIC15IHx8IHRydWUKClBLR1M9Igp0ZXJtdXgtYXBpCmFuZHJvaWQtdG9vbHMKcHl0aG9uCnB5dGhvbi1waXAKZ2l0CmN1cmwKd2dldAp1bnppcAp6aXAKb3BlbnNzaAp1c2J1dGlscwpjbGFuZwpjbWFrZQptYWtlCnBrZy1jb25maWcKYXV0b2NvbmYKYXV0b21ha2UKbGlidG9vbApsaWJ1c2IKY29yZXV0aWxzCmdhd2sKZ3JlcApzZWQKd2hpY2gKb3BlbnNzbApyZWFkbGluZQpsaWJ6aXAKemxpYgpsaWJjdXJsCmxpYnhtbDIKeHotdXRpbHMKbGlic29kaXVtCiIKCmZvciBwIGluICRQS0dTOyBkbwogIGlmIGFwdC1jYWNoZSBzaG93ICIkcCIgPi9kZXYvbnVsbCAyPiYxOyB0aGVuCiAgICBlY2hvCiAgICBlY2hvICJbUEtHXSAkcCIKICAgIHBrZyBpbnN0YWxsIC15ICIkcCIgfHwgZWNobyAiV0FSTjogZmFpbGVkIHRvIGluc3RhbGwgJHAiCiAgZWxzZQogICAgZWNobyAiSU5GTzogbm8gVGVybXV4IHBhY2thZ2UgbmFtZWQgJHAiCiAgZmkKZG9uZQoKbWtkaXIgLXAgIiRIT01FLy50ZXJtdXgiClBST1A9IiRIT01FLy50ZXJtdXgvdGVybXV4LnByb3BlcnRpZXMiCnRvdWNoICIkUFJPUCIKaWYgZ3JlcCAtcUUgJ15bWzpzcGFjZTpdXSphbGxvdy1leHRlcm5hbC1hcHBzW1s6c3BhY2U6XV0qPScgIiRQUk9QIjsgdGhlbgogIHNlZCAtaSAncy9eW1s6c3BhY2U6XV0qYWxsb3ctZXh0ZXJuYWwtYXBwc1tbOnNwYWNlOl1dKj0uKi9hbGxvdy1leHRlcm5hbC1hcHBzID0gdHJ1ZS8nICIkUFJPUCIKZWxzZQogIHByaW50ZiAnXG5hbGxvdy1leHRlcm5hbC1hcHBzID0gdHJ1ZVxuJyA+PiAiJFBST1AiCmZpCnRlcm11eC1yZWxvYWQtc2V0dGluZ3MgPi9kZXYvbnVsbCAyPiYxIHx8IHRydWUKCmVjaG8KZWNobyAiPT09IE1US0NMSUVOVCA9PT0iCk1USz0iJEhPTUUvdG9vbHMvcm9vdGZvcmdlL210a2NsaWVudCIKbWtkaXIgLXAgIiRIT01FL3Rvb2xzL3Jvb3Rmb3JnZSIKCmlmIFsgISAtZCAiJE1USy8uZ2l0IiBdOyB0aGVuCiAgcm0gLXJmICIkTVRLIgogIGdpdCBjbG9uZSAtLWRlcHRoPTEgaHR0cHM6Ly9naXRodWIuY29tL2JrZXJsZXIvbXRrY2xpZW50LmdpdCAiJE1USyIgfHwgdHJ1ZQplbHNlCiAgZ2l0IC1DICIkTVRLIiBwdWxsIC0tZmYtb25seSB8fCB0cnVlCmZpCgppZiBbIC1mICIkTVRLL210ay5weSIgXTsgdGhlbgogIFsgLXggIiRNVEsvLnZlbnYvYmluL3B5dGhvbiIgXSB8fCBweXRob24gLW0gdmVudiAiJE1USy8udmVudiIgfHwgdHJ1ZQogIFBZPSIkTVRLLy52ZW52L2Jpbi9weXRob24iCgogIGlmIFsgLXggIiRQWSIgXTsgdGhlbgogICAgIiRQWSIgLW0gcGlwIGluc3RhbGwgLS11cGdyYWRlIHBpcCBzZXR1cHRvb2xzIHdoZWVsIHx8IHRydWUKICAgIGZvciBwIGluIHB5dXNiIHB5Y3J5cHRvZG9tZSBweWNyeXB0b2RvbWV4IGNvbG9yYW1hIHB5c2VyaWFsIG1mdXNlcHkgY2Fwc3RvbmUgdW5pY29ybiBrZXlzdG9uZS1lbmdpbmU7IGRvCiAgICAgICIkUFkiIC1tIHBpcCBpbnN0YWxsICIkcCIgfHwgZWNobyAiV0FSTjogTVRLIGRlcGVuZGVuY3kgZmFpbGVkOiAkcCIKICAgIGRvbmUKCiAgICBTRVJJQUw9IiRNVEsvbXRrY2xpZW50L0xpYnJhcnkvQ29ubmVjdGlvbi9zZXJpYWxsaWIucHkiCiAgICBpZiBbIC1mICIkU0VSSUFMIiBdICYmIGdyZXAgLXEgJ15pbXBvcnQgc2VyaWFsLnRvb2xzLmxpc3RfcG9ydHMnICIkU0VSSUFMIiAyPi9kZXYvbnVsbCAmJiAhIGdyZXAgLXEgJ1JPT1RGT1JHRV9BTkRST0lEX0xJU1RfUE9SVFMnICIkU0VSSUFMIjsgdGhlbgogICAgICAiJFBZIiAtICIkU0VSSUFMIiA8PCdQWScKZnJvbSBwYXRobGliIGltcG9ydCBQYXRoCmltcG9ydCBzeXMKcCA9IFBhdGgoc3lzLmFyZ3ZbMV0pCnMgPSBwLnJlYWRfdGV4dChlbmNvZGluZz0idXRmLTgiKQpvbGQgPSAiaW1wb3J0IHNlcmlhbC50b29scy5saXN0X3BvcnRzIgpuZXcgPSAnJycjIFJPT1RGT1JHRV9BTkRST0lEX0xJU1RfUE9SVFMKdHJ5OgogICAgaW1wb3J0IHNlcmlhbC50b29scy5saXN0X3BvcnRzCmV4Y2VwdCBJbXBvcnRFcnJvcjoKICAgIGlmIHN5cy5wbGF0Zm9ybSA9PSAiYW5kcm9pZCI6CiAgICAgICAgaW1wb3J0IHR5cGVzCiAgICAgICAgaWYgbm90IGhhc2F0dHIoc2VyaWFsLCAidG9vbHMiKToKICAgICAgICAgICAgc2VyaWFsLnRvb2xzID0gdHlwZXMuU2ltcGxlTmFtZXNwYWNlKCkKICAgICAgICBzZXJpYWwudG9vbHMubGlzdF9wb3J0cyA9IHR5cGVzLlNpbXBsZU5hbWVzcGFjZShjb21wb3J0cz1sYW1iZGE6IFtdKQogICAgZWxzZToKICAgICAgICByYWlzZScnJwppZiBvbGQgaW4gczoKICAgIHAud3JpdGVfdGV4dChzLnJlcGxhY2Uob2xkLCBuZXcsIDEpLCBlbmNvZGluZz0idXRmLTgiKQpQWQogICAgZmkKCiAgICBjYXQgPiAiJFBSRUZJWC9iaW4vbXRrIiA8PEVPRgojIS9kYXRhL2RhdGEvY29tLnRlcm11eC9maWxlcy91c3IvYmluL2Jhc2gKY2QgIiRNVEsiIHx8IGV4aXQgMQpleHBvcnQgUFlUSE9OUEFUSD0iJE1USyIKZXhlYyAiJFBZIiAiJE1USy9tdGsucHkiICJcJEAiCkVPRgogICAgY2htb2QgNzU1ICIkUFJFRklYL2Jpbi9tdGsiCiAgZmkKZmkKCmVjaG8KZWNobyAiPT09IENPUkUgSEVBTFRIID09PSIKZm9yIHggaW4gYWRiIGZhc3Rib290IHB5dGhvbiBnaXQgY3VybCB0ZXJtdXgtdXNiIG10azsgZG8KICBwcmludGYgIiUtMThzIDogIiAiJHgiCiAgY29tbWFuZCAtdiAiJHgiIDI+L2Rldi9udWxsIHx8IGVjaG8gTUlTU0lORwpkb25lCg=="
    const val APPLE = "c2V0ICtlCmVjaG8gIj09PSBST09URk9SR0UgQVBQTEUgVE9PTCBSRVBBSVIgPT09IgpleHBvcnQgREVCSUFOX0ZST05URU5EPW5vbmludGVyYWN0aXZlCnBrZyB1cGRhdGUgLXkgfHwgdHJ1ZQoKZm9yIHAgaW4gd2hpY2ggZ2l0IGNsYW5nIG1ha2UgYXV0b2NvbmYgYXV0b21ha2UgbGlidG9vbCBwa2ctY29uZmlnIGxpYnVzYiBsaWJ6aXAgbGlicGxpc3QgbGliaW1vYmlsZWRldmljZSBsaWJpbW9iaWxlZGV2aWNlLWdsdWUgbGlidXNibXV4ZCBsaWJ0YXRzdSBjdXJsIG9wZW5zc2wgcmVhZGxpbmUgemxpYjsgZG8KICBpZiBhcHQtY2FjaGUgc2hvdyAiJHAiID4vZGV2L251bGwgMj4mMTsgdGhlbgogICAgcGtnIGluc3RhbGwgLXkgIiRwIiB8fCBlY2hvICJXQVJOOiBmYWlsZWQgJHAiCiAgZmkKZG9uZQoKUkY9IiRIT01FLy5yb290Zm9yZ2UtdG9vbGNoYWluIgpTUkM9IiRIT01FL3Rvb2xzL3Jvb3Rmb3JnZS9hcHBsZS1zcmMiCm1rZGlyIC1wICIkUkYvYmluIiAiJFJGL2xpYiIgIiRTUkMiCgpleHBvcnQgUEFUSD0iJFBSRUZJWC9iaW46JFJGL2JpbjokUEFUSCIKZXhwb3J0IFBLR19DT05GSUdfUEFUSD0iJFJGL2xpYi9wa2djb25maWc6JFJGL3NoYXJlL3BrZ2NvbmZpZzokUFJFRklYL2xpYi9wa2djb25maWc6JFBSRUZJWC9zaGFyZS9wa2djb25maWciCmV4cG9ydCBDUFBGTEFHUz0iLUkkUkYvaW5jbHVkZSAtSSRQUkVGSVgvaW5jbHVkZSIKZXhwb3J0IENGTEFHUz0iJENQUEZMQUdTIgpleHBvcnQgQ1hYRkxBR1M9IiRDUFBGTEFHUyIKZXhwb3J0IExERkxBR1M9Ii1MJFJGL2xpYiAtTCRQUkVGSVgvbGliIgpleHBvcnQgTERfTElCUkFSWV9QQVRIPSIkUkYvbGliOiRQUkVGSVgvbGliOiR7TERfTElCUkFSWV9QQVRIOi19IgoKYnVpbGRfYXV0bygpIHsKICBuYW1lPSIkMSIKICB1cmw9IiQyIgogIGRpcj0iJFNSQy8kbmFtZSIKCiAgZWNobwogIGVjaG8gIi0tLS0tICRuYW1lIC0tLS0tIgoKICBpZiBbICEgLWQgIiRkaXIvLmdpdCIgXTsgdGhlbgogICAgcm0gLXJmICIkZGlyIgogICAgZ2l0IGNsb25lIC0tZGVwdGg9MSAiJHVybCIgIiRkaXIiIHx8IHJldHVybiAxCiAgZWxzZQogICAgZ2l0IC1DICIkZGlyIiByZXNldCAtLWhhcmQgSEVBRCA+L2Rldi9udWxsIDI+JjEgfHwgdHJ1ZQogICAgZ2l0IC1DICIkZGlyIiBjbGVhbiAtZmR4ID4vZGV2L251bGwgMj4mMSB8fCB0cnVlCiAgICBnaXQgLUMgIiRkaXIiIHB1bGwgLS1mZi1vbmx5IHx8IHRydWUKICBmaQoKICBjZCAiJGRpciIgfHwgcmV0dXJuIDEKICBjaG1vZCAreCBhdXRvZ2VuLnNoIGdpdC12ZXJzaW9uLWdlbiAyPi9kZXYvbnVsbCB8fCB0cnVlCiAgbWFrZSBkaXN0Y2xlYW4gPi9kZXYvbnVsbCAyPiYxIHx8IHRydWUKCiAgLi9hdXRvZ2VuLnNoIC0tcHJlZml4PSIkUkYiIC0tZGlzYWJsZS1zdGF0aWMgfHwgcmV0dXJuIDEKICBtYWtlIC1qMiB8fCByZXR1cm4gMQogIG1ha2UgaW5zdGFsbCB8fCByZXR1cm4gMQogIHJldHVybiAwCn0KCmJ1aWxkX2F1dG8gImxpYmltb2JpbGVkZXZpY2UtZ2x1ZSIgImh0dHBzOi8vZ2l0aHViLmNvbS9saWJpbW9iaWxlZGV2aWNlL2xpYmltb2JpbGVkZXZpY2UtZ2x1ZS5naXQiIHx8IFwKICBlY2hvICJXQVJOOiBsb2NhbCBsaWJpbW9iaWxlZGV2aWNlLWdsdWUgYnVpbGQgZmFpbGVkOyBzeXN0ZW0gcGFja2FnZSBtYXkgc3RpbGwgYmUgdXNhYmxlLiIKCmJ1aWxkX2F1dG8gImxpYnRhdHN1IiAiaHR0cHM6Ly9naXRodWIuY29tL2xpYmltb2JpbGVkZXZpY2UvbGlidGF0c3UuZ2l0IiB8fCBcCiAgZWNobyAiV0FSTjogbG9jYWwgbGlidGF0c3UgYnVpbGQgZmFpbGVkOyBzeXN0ZW0gcGFja2FnZSBtYXkgc3RpbGwgYmUgdXNhYmxlLiIKCklSRUM9IiRTUkMvbGliaXJlY292ZXJ5IgppZiBbICEgLWQgIiRJUkVDLy5naXQiIF07IHRoZW4KICBnaXQgY2xvbmUgLS1kZXB0aD0xIGh0dHBzOi8vZ2l0aHViLmNvbS9saWJpbW9iaWxlZGV2aWNlL2xpYmlyZWNvdmVyeS5naXQgIiRJUkVDIiB8fCB0cnVlCmVsc2UKICBnaXQgLUMgIiRJUkVDIiByZXNldCAtLWhhcmQgSEVBRCA+L2Rldi9udWxsIDI+JjEgfHwgdHJ1ZQogIGdpdCAtQyAiJElSRUMiIGNsZWFuIC1mZHggPi9kZXYvbnVsbCAyPiYxIHx8IHRydWUKICBnaXQgLUMgIiRJUkVDIiBwdWxsIC0tZmYtb25seSB8fCB0cnVlCmZpCgppZiBbIC1mICIkSVJFQy9zcmMvbGliaXJlY292ZXJ5LmMiIF07IHRoZW4KICBweXRob24gLSAiJElSRUMvc3JjL2xpYmlyZWNvdmVyeS5jIiA8PCdQWScKZnJvbSBwYXRobGliIGltcG9ydCBQYXRoCmltcG9ydCBzeXMKcCA9IFBhdGgoc3lzLmFyZ3ZbMV0pCnMgPSBwLnJlYWRfdGV4dChlbmNvZGluZz0idXRmLTgiKQppZiAiI2luY2x1ZGUgPHN0cmluZ3MuaD4iIG5vdCBpbiBzOgogICAgaWYgIiNpbmNsdWRlIDxzdHJpbmcuaD4iIGluIHM6CiAgICAgICAgcyA9IHMucmVwbGFjZSgiI2luY2x1ZGUgPHN0cmluZy5oPiIsICIjaW5jbHVkZSA8c3RyaW5nLmg+XG4jaW5jbHVkZSA8c3RyaW5ncy5oPiIsIDEpCiAgICBlbHNlOgogICAgICAgIHMgPSAiI2luY2x1ZGUgPHN0cmluZ3MuaD5cbiIgKyBzCnMgPSBzLnJlcGxhY2UoCiAgICAiYnplcm8oJnRyYW5zZmVyLCBzaXplb2Yoc3RydWN0IGlyZWN2X2FzeW5jX3RyYW5zZmVyKSk7IiwKICAgICJtZW1zZXQoJnRyYW5zZmVyLCAwLCBzaXplb2Yoc3RydWN0IGlyZWN2X2FzeW5jX3RyYW5zZmVyKSk7IgopCnAud3JpdGVfdGV4dChzLCBlbmNvZGluZz0idXRmLTgiKQpQWQogIGNkICIkSVJFQyIgfHwgdHJ1ZQogIGNobW9kICt4IGF1dG9nZW4uc2ggZ2l0LXZlcnNpb24tZ2VuIDI+L2Rldi9udWxsIHx8IHRydWUKICBtYWtlIGRpc3RjbGVhbiA+L2Rldi9udWxsIDI+JjEgfHwgdHJ1ZQogIC4vYXV0b2dlbi5zaCAtLXByZWZpeD0iJFJGIiAtLWRpc2FibGUtc3RhdGljICYmIG1ha2UgLWoyICYmIG1ha2UgaW5zdGFsbCB8fCBcCiAgICBlY2hvICJXQVJOOiBsaWJpcmVjb3ZlcnkgYnVpbGQgZmFpbGVkIgpmaQoKYnVpbGRfYXV0byAiaWRldmljZWluc3RhbGxlciIgImh0dHBzOi8vZ2l0aHViLmNvbS9saWJpbW9iaWxlZGV2aWNlL2lkZXZpY2VpbnN0YWxsZXIuZ2l0IiB8fCBcCiAgZWNobyAiV0FSTjogaWRldmljZWluc3RhbGxlciBidWlsZCBmYWlsZWQiCgpidWlsZF9hdXRvICJpZGV2aWNlcmVzdG9yZSIgImh0dHBzOi8vZ2l0aHViLmNvbS9saWJpbW9iaWxlZGV2aWNlL2lkZXZpY2VyZXN0b3JlLmdpdCIgfHwgXAogIGVjaG8gIldBUk46IGlkZXZpY2VyZXN0b3JlIGJ1aWxkIGZhaWxlZCIKCmZvciBjbWQgaW4gaXJlY292ZXJ5IGlkZXZpY2VpbnN0YWxsZXIgaWRldmljZXJlc3RvcmU7IGRvCiAgaWYgWyAteCAiJFJGL2Jpbi8kY21kIiBdOyB0aGVuCiAgICBjYXQgPiAiJFBSRUZJWC9iaW4vJGNtZCIgPDxFT0YKIyEvZGF0YS9kYXRhL2NvbS50ZXJtdXgvZmlsZXMvdXNyL2Jpbi9iYXNoCmV4cG9ydCBMRF9MSUJSQVJZX1BBVEg9IiRSRi9saWI6JFBSRUZJWC9saWI6XCR7TERfTElCUkFSWV9QQVRIOi19IgpleHBvcnQgUEtHX0NPTkZJR19QQVRIPSIkUkYvbGliL3BrZ2NvbmZpZzokUkYvc2hhcmUvcGtnY29uZmlnOiRQUkVGSVgvbGliL3BrZ2NvbmZpZzokUFJFRklYL3NoYXJlL3BrZ2NvbmZpZyIKZXhlYyAiJFJGL2Jpbi8kY21kIiAiXCRAIgpFT0YKICAgIGNobW9kIDc1NSAiJFBSRUZJWC9iaW4vJGNtZCIKICBmaQpkb25lCgplY2hvCmVjaG8gIj09PSBBUFBMRSBIRUFMVEggPT09Igpmb3IgeCBpbiBpcmVjb3ZlcnkgaWRldmljZV9pZCBpZGV2aWNlaW5mbyBpZGV2aWNlcGFpciBpZGV2aWNlYmFja3VwMiBpZGV2aWNlaW5zdGFsbGVyIGlkZXZpY2VyZXN0b3JlOyBkbwogIHByaW50ZiAiJS0yMHMgOiAiICIkeCIKICBjb21tYW5kIC12ICIkeCIgMj4vZGV2L251bGwgfHwgZWNobyBNSVNTSU5HCmRvbmUK"
    const val EDL = "c2V0ICtlCmVjaG8gIj09PSBST09URk9SR0UgUVVBTENPTU0gRURMIElOU1RBTEwgPT09IgpleHBvcnQgREVCSUFOX0ZST05URU5EPW5vbmludGVyYWN0aXZlCgpmb3IgcCBpbiBnaXQgcHl0aG9uIHB5dGhvbi1waXAgY2xhbmcgbWFrZSBwa2ctY29uZmlnIGxpYnVzYiBsaWJzb2RpdW07IGRvCiAgaWYgYXB0LWNhY2hlIHNob3cgIiRwIiA+L2Rldi9udWxsIDI+JjE7IHRoZW4KICAgIHBrZyBpbnN0YWxsIC15ICIkcCIgfHwgZWNobyAiV0FSTjogZmFpbGVkICRwIgogIGZpCmRvbmUKClJPT1Q9IiRIT01FL3Rvb2xzL3Jvb3Rmb3JnZS9lZGwiClZFTlY9IiRIT01FL3Rvb2xzL3Jvb3Rmb3JnZS9lZGwtdmVudiIKbWtkaXIgLXAgIiRIT01FL3Rvb2xzL3Jvb3Rmb3JnZSIKCmlmIFsgISAtZCAiJFJPT1QvLmdpdCIgXTsgdGhlbgogIHJtIC1yZiAiJFJPT1QiCiAgZ2l0IGNsb25lIGh0dHBzOi8vZ2l0aHViLmNvbS9ia2VybGVyL2VkbC5naXQgIiRST09UIiB8fCBleGl0IDIKZWxzZQogIGdpdCAtQyAiJFJPT1QiIHJlc2V0IC0taGFyZCBIRUFEID4vZGV2L251bGwgMj4mMSB8fCB0cnVlCiAgZ2l0IC1DICIkUk9PVCIgY2xlYW4gLWZkID4vZGV2L251bGwgMj4mMSB8fCB0cnVlCiAgZ2l0IC1DICIkUk9PVCIgcHVsbCAtLWZmLW9ubHkgfHwgdHJ1ZQpmaQoKZ2l0IC1DICIkUk9PVCIgc3VibW9kdWxlIHVwZGF0ZSAtLWluaXQgLS1yZWN1cnNpdmUgfHwgdHJ1ZQoKcm0gLXJmICIkVkVOViIKcHl0aG9uIC1tIHZlbnYgIiRWRU5WIiB8fCBleGl0IDMKUFk9IiRWRU5WL2Jpbi9weXRob24iCiIkUFkiIC1tIHBpcCBpbnN0YWxsIC0tdXBncmFkZSBwaXAgc2V0dXB0b29scyB3aGVlbCB8fCB0cnVlCgojIFRlcm11eC9QeXRob24gMy4xNCBjb3JlIHJ1bnRpbWU6CiMgZG8gbm90IGluc3RhbGwgRXhzY3JpcHQgKFB5TmFDbCBjaGFpbikgb3Iga2V5c3RvbmUtZW5naW5lLgpDT1JFX0RFUFM9IgpweXVzYgpweXNlcmlhbApkb2NvcHQKcHljcnlwdG9kb21lCnB5Y3J5cHRvZG9tZXgKbHhtbApjb2xvcmFtYQpjYXBzdG9uZQpxcmNvZGUKcmVxdWVzdHMKcGFzc2xpYgpweWx6bWEKIgoKZm9yIGRlcCBpbiAkQ09SRV9ERVBTOyBkbwogIGVjaG8gIkluc3RhbGxpbmcgJGRlcC4uLiIKICAiJFBZIiAtbSBwaXAgaW5zdGFsbCAiJGRlcCIgfHwgZWNobyAiV0FSTjogZGVwZW5kZW5jeSBmYWlsZWQ6ICRkZXAiCmRvbmUKCmNhdCA+ICIkUFJFRklYL2Jpbi9lZGwiIDw8RU9GCiMhL2RhdGEvZGF0YS9jb20udGVybXV4L2ZpbGVzL3Vzci9iaW4vYmFzaApjZCAiJFJPT1QiIHx8IGV4aXQgMQpleHBvcnQgUFlUSE9OUEFUSD0iJFJPT1QiCmV4ZWMgIiRQWSIgIiRST09UL2VkbC5weSIgIlwkQCIKRU9GCmNobW9kIDc1NSAiJFBSRUZJWC9iaW4vZWRsIgoKZWNobwpwcmludGYgIiUtMjBzIDogIiAiZWRsIgpjb21tYW5kIC12IGVkbCAyPi9kZXYvbnVsbCB8fCBlY2hvIE1JU1NJTkcKZWRsIC1oIDI+JjEgfCBoZWFkIC0yMCB8fCB0cnVlCg=="
    const val HEIMDALL = "c2V0ICtlCmVjaG8gIj09PSBST09URk9SR0UgU0FNU1VORyBIRUlNREFMTCBCVUlMRCA9PT0iCmV4cG9ydCBERUJJQU5fRlJPTlRFTkQ9bm9uaW50ZXJhY3RpdmUKCmZvciBwIGluIGdpdCBjbGFuZyBjbWFrZSBtYWtlIHBrZy1jb25maWcgbGlidXNiIGxpYnhtbDI7IGRvCiAgaWYgYXB0LWNhY2hlIHNob3cgIiRwIiA+L2Rldi9udWxsIDI+JjE7IHRoZW4KICAgIHBrZyBpbnN0YWxsIC15ICIkcCIgfHwgZWNobyAiV0FSTjogZmFpbGVkICRwIgogIGZpCmRvbmUKClJPT1Q9IiRIT01FL3Rvb2xzL3Jvb3Rmb3JnZS9IZWltZGFsbCIKQlVJTEQ9IiRST09UL2J1aWxkIgpSRj0iJEhPTUUvLnJvb3Rmb3JnZS10b29sY2hhaW4iCm1rZGlyIC1wICIkSE9NRS90b29scy9yb290Zm9yZ2UiICIkUkYvYmluIgoKaWYgWyAhIC1kICIkUk9PVC8uZ2l0IiBdOyB0aGVuCiAgcm0gLXJmICIkUk9PVCIKICBnaXQgY2xvbmUgLS1kZXB0aD0xIGh0dHBzOi8vZ2l0aHViLmNvbS9CZW5qYW1pbi1Eb2JlbGwvSGVpbWRhbGwuZ2l0ICIkUk9PVCIgfHwgZXhpdCAyCmVsc2UKICBnaXQgLUMgIiRST09UIiByZXNldCAtLWhhcmQgSEVBRCA+L2Rldi9udWxsIDI+JjEgfHwgdHJ1ZQogIGdpdCAtQyAiJFJPT1QiIGNsZWFuIC1mZHggPi9kZXYvbnVsbCAyPiYxIHx8IHRydWUKICBnaXQgLUMgIiRST09UIiBwdWxsIC0tZmYtb25seSB8fCB0cnVlCmZpCgpMSUJVU0JfSU5DTFVERURJUj0iJChwa2ctY29uZmlnIC0tdmFyaWFibGU9aW5jbHVkZWRpciBsaWJ1c2ItMS4wIDI+L2Rldi9udWxsKSIKTElCVVNCX0xJQkRJUj0iJChwa2ctY29uZmlnIC0tdmFyaWFibGU9bGliZGlyIGxpYnVzYi0xLjAgMj4vZGV2L251bGwpIgoKWyAteiAiJExJQlVTQl9JTkNMVURFRElSIiBdICYmIExJQlVTQl9JTkNMVURFRElSPSIkUFJFRklYL2luY2x1ZGUiClsgLXogIiRMSUJVU0JfTElCRElSIiBdICYmIExJQlVTQl9MSUJESVI9IiRQUkVGSVgvbGliIgoKaWYgWyAtZiAiJExJQlVTQl9JTkNMVURFRElSL2xpYnVzYi0xLjAvbGlidXNiLmgiIF07IHRoZW4KICBMSUJVU0JfSU5DTFVERT0iJExJQlVTQl9JTkNMVURFRElSL2xpYnVzYi0xLjAiCmVsaWYgWyAtZiAiJExJQlVTQl9JTkNMVURFRElSL2xpYnVzYi5oIiBdOyB0aGVuCiAgTElCVVNCX0lOQ0xVREU9IiRMSUJVU0JfSU5DTFVERURJUiIKZWxzZQogIExJQlVTQl9JTkNMVURFPSIkUFJFRklYL2luY2x1ZGUvbGlidXNiLTEuMCIKZmkKCkxJQlVTQl9MSUJSQVJZPSIkKGZpbmQgIiRMSUJVU0JfTElCRElSIiAtbWF4ZGVwdGggMSBcCiAgXCggLW5hbWUgJ2xpYnVzYi0xLjAuc28nIC1vIC1uYW1lICdsaWJ1c2ItMS4wLnNvLionIFwpIFwKICAtcHJpbnQgLXF1aXQgMj4vZGV2L251bGwpIgoKZWNobyAibGlidXNiIGluY2x1ZGU6ICRMSUJVU0JfSU5DTFVERSIKZWNobyAibGlidXNiIGxpYnJhcnk6ICR7TElCVVNCX0xJQlJBUlk6LU5PVCBGT1VORH0iCgpybSAtcmYgIiRCVUlMRCIKCmlmIFsgLXogIiRMSUJVU0JfTElCUkFSWSIgXSB8fCBbICEgLWYgIiRMSUJVU0JfSU5DTFVERS9saWJ1c2IuaCIgXTsgdGhlbgogIGVjaG8gIkhlaW1kYWxsOiBUZXJtdXggbGlidXNiIGZpbGVzIGNvdWxkIG5vdCBiZSByZXNvbHZlZC4iCiAgZXhpdCAwCmZpCgpjbWFrZSBcCiAgLVMgIiRST09UIiBcCiAgLUIgIiRCVUlMRCIgXAogIC1ERElTQUJMRV9GUk9OVEVORD1PTiBcCiAgLURDTUFLRV9CVUlMRF9UWVBFPVJlbGVhc2UgXAogIC1EQ01BS0VfUE9MSUNZX1ZFUlNJT05fTUlOSU1VTT0zLjUgXAogIC1ETElCVVNCX0lOQ0xVREVfRElSPSIkTElCVVNCX0lOQ0xVREUiIFwKICAtRExJQlVTQl9MSUJSQVJZPSIkTElCVVNCX0xJQlJBUlkiCgpSQz0kPwoKaWYgWyAiJFJDIiAtZXEgMCBdOyB0aGVuCiAgY21ha2UgLS1idWlsZCAiJEJVSUxEIiAtLXBhcmFsbGVsIDIKICBSQz0kPwpmaQoKQklOPSIkKGZpbmQgIiRCVUlMRCIgLXR5cGUgZiAtbmFtZSBoZWltZGFsbCAtcGVybSAtMTExIC1wcmludCAtcXVpdCAyPi9kZXYvbnVsbCkiCgppZiBbICIkUkMiIC1lcSAwIF0gJiYgWyAtbiAiJEJJTiIgXTsgdGhlbgogIGNwIC1mICIkQklOIiAiJFJGL2Jpbi9oZWltZGFsbCIKICBjaG1vZCA3NTUgIiRSRi9iaW4vaGVpbWRhbGwiCgogIGNhdCA+ICIkUFJFRklYL2Jpbi9oZWltZGFsbCIgPDxFT0YKIyEvZGF0YS9kYXRhL2NvbS50ZXJtdXgvZmlsZXMvdXNyL2Jpbi9iYXNoCmV4cG9ydCBMRF9MSUJSQVJZX1BBVEg9IiRSRi9saWI6JFBSRUZJWC9saWI6XCR7TERfTElCUkFSWV9QQVRIOi19IgpleGVjICIkUkYvYmluL2hlaW1kYWxsIiAiXCRAIgpFT0YKCiAgY2htb2QgNzU1ICIkUFJFRklYL2Jpbi9oZWltZGFsbCIKICBlY2hvICJIZWltZGFsbCBpbnN0YWxsZWQuIgplbHNlCiAgZWNobyAiSGVpbWRhbGwgc291cmNlIGJ1aWxkIGZhaWxlZCBvbiB0aGlzIEFuZHJvaWQvVGVybXV4IGNvbWJpbmF0aW9uLiIKZmkKCmVjaG8KcHJpbnRmICIlLTIwcyA6ICIgImhlaW1kYWxsIgpjb21tYW5kIC12IGhlaW1kYWxsIDI+L2Rldi9udWxsIHx8IGVjaG8gTUlTU0lORwpoZWltZGFsbCB2ZXJzaW9uIDI+JjEgfCBoZWFkIC0xMCB8fCB0cnVlCg=="
    const val HEALTH = "c2V0ICtlCmVjaG8gIj09PSBST09URk9SR0UgRlVMTCBUT09MIEhFQUxUSCA9PT0iCmVjaG8gIkRhdGU6ICQoZGF0ZSAtSXMgMj4vZGV2L251bGwgfHwgZGF0ZSkiCmVjaG8gIlBSRUZJWDogJFBSRUZJWCIKZWNobwplY2hvICItLS0gVGVybXV4IGJyaWRnZSAtLS0iCmdyZXAgLUUgJ15bWzpzcGFjZTpdXSphbGxvdy1leHRlcm5hbC1hcHBzJyAiJEhPTUUvLnRlcm11eC90ZXJtdXgucHJvcGVydGllcyIgMj4vZGV2L251bGwgfHwgZWNobyAiYWxsb3ctZXh0ZXJuYWwtYXBwczogTk9UIENPTkZJR1VSRUQiCmVjaG8KZWNobyAiLS0tIFRvb2xzIC0tLSIKZm9yIHggaW4gYWRiIGZhc3Rib290IG10ayBlZGwgaGVpbWRhbGwgaXJlY292ZXJ5IGlkZXZpY2VfaWQgaWRldmljZWluZm8gaWRldmljZXBhaXIgaWRldmljZWJhY2t1cDIgaWRldmljZWluc3RhbGxlciBpZGV2aWNlcmVzdG9yZSB0ZXJtdXgtdXNiIHB5dGhvbiBnaXQgY3VybDsgZG8KICBwcmludGYgIiUtMjBzIDogIiAiJHgiCiAgY29tbWFuZCAtdiAiJHgiIDI+L2Rldi9udWxsIHx8IGVjaG8gTUlTU0lORwpkb25lCmVjaG8KZWNobyAiLS0tIFVTQiAtLS0iCnRlcm11eC11c2IgLWwgMj4mMSB8fCB0cnVlCmVjaG8KZWNobyAiLS0tIEFEQiAtLS0iCmFkYiBkZXZpY2VzIC1sIDI+JjEgfHwgdHJ1ZQplY2hvCmVjaG8gIi0tLSBGYXN0Ym9vdCAtLS0iCmZhc3Rib290IGRldmljZXMgMj4mMSB8fCB0cnVlCg=="

    fun decode(value: String): String =
        String(Base64.decode(value, Base64.DEFAULT), Charsets.UTF_8)
}

private data class InstallerAction(
    val title: String,
    val description: String,
    val payload: String,
    val timeoutMs: Long,
)

private val installerActions = listOf(
    InstallerAction(
        "Configure Termux Bridge",
        "Enables allow-external-apps, reloads Termux settings and creates a harmless bridge-test helper.",
        ToolPayloads.CONFIGURE,
        120_000L,
    ),
    InstallerAction(
        "Install Core Android + MTK Tools",
        "Installs ADB, Fastboot, Termux:API CLI, build tools and repairs/installs MTKClient with Android serial-enumeration compatibility.",
        ToolPayloads.CORE,
        1_800_000L,
    ),
    InstallerAction(
        "Repair Apple Tools",
        "Builds/repairs libirecovery, irecovery, ideviceinstaller and idevicerestore from official libimobiledevice sources.",
        ToolPayloads.APPLE,
        2_400_000L,
    ),
    InstallerAction(
        "Install Qualcomm EDL",
        "Installs bkerler EDL core runtime in an isolated Python environment while avoiding incompatible Exscript/PyNaCl and keystone-engine builds on current Termux/Python.",
        ToolPayloads.EDL,
        1_800_000L,
    ),
    InstallerAction(
        "Build Samsung Heimdall",
        "Attempts a CLI-only Heimdall build with the CMake compatibility override and explicit Termux libusb paths.",
        ToolPayloads.HEIMDALL,
        1_200_000L,
    ),
)

@Composable
fun ToolSetupScreen(navController: NavHostController) {
    val context = LocalContext.current
    val bridge = remember { TermuxBridgeManager(context) }
    val scope = rememberCoroutineScope()

    var busy by remember { mutableStateOf(false) }
    var output by remember {
        mutableStateOf(
            "Tool Setup ready.\n" +
                "Install/repair actions modify the Termux tool environment only; " +
                "they do not flash a connected device."
        )
    }

    fun runOne(action: InstallerAction) {
        scope.launch {
            busy = true
            output = "=== ${action.title} ===\nStarting..."
            val result = bridge.run(
                ToolPayloads.decode(action.payload),
                action.timeoutMs,
            )
            output =
                "=== ${action.title} ===\n" +
                    "exit=${result.exitCode}\n" +
                    result.combined
            busy = false
        }
    }

    fun runHealth() {
        scope.launch {
            busy = true
            output = "=== Full Tool Health ===\nChecking..."
            val result = bridge.run(
                ToolPayloads.decode(ToolPayloads.HEALTH),
                300_000L,
            )
            output =
                "=== Full Tool Health ===\n" +
                    "exit=${result.exitCode}\n" +
                    result.combined
            busy = false
        }
    }

    fun runAll() {
        scope.launch {
            busy = true
            val log = StringBuilder("=== INSTALL / REPAIR ALL ===\n")

            for (action in installerActions) {
                log.append("\n\n>>> ").append(action.title).append("\n")
                output = log.toString()

                val result = bridge.run(
                    ToolPayloads.decode(action.payload),
                    action.timeoutMs,
                )

                log.append("exit=").append(result.exitCode).append("\n")
                log.append(result.combined.ifBlank { "(no output)" })
                output = log.toString()
            }

            log.append("\n\n>>> FINAL HEALTH\n")
            output = log.toString()

            val healthResult = bridge.run(
                ToolPayloads.decode(ToolPayloads.HEALTH),
                300_000L,
            )
            log.append("exit=").append(healthResult.exitCode).append("\n")
            log.append(healthResult.combined)

            output = log.toString()
            busy = false
        }
    }

    OmertaScaffold(navController, "Install + Configure Tools") { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(14.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("ROOTFORGE Tool Setup", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Termux installed: ${if (bridge.isInstalled()) "YES" else "NO"}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "RUN_COMMAND permission: ${if (bridge.permissionGranted()) "GRANTED" else "NOT GRANTED"}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Package/source installation needs internet. Health checks and already-installed tools can work offline.",
                        style = MaterialTheme.typography.bodySmall,
                    )

                    OutlinedButton(
                        onClick = {
                            context.packageManager
                                .getLaunchIntentForPackage(TermuxBridgeManager.TERMUX_PACKAGE)
                                ?.let(context::startActivity)
                        },
                        enabled = bridge.isInstalled() && !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Termux")
                    }

                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            )
                            context.startActivity(intent)
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open ROOTFORGE App Permissions")
                    }
                }
            }

            Button(
                onClick = { runAll() },
                enabled = !busy && bridge.isInstalled(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (busy) "Installer busy..." else "Install / Repair All Tools")
            }

            OutlinedButton(
                onClick = { runHealth() },
                enabled = !busy && bridge.isInstalled(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Run Full Tool Health")
            }

            installerActions.forEach { action ->
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(action.title, style = MaterialTheme.typography.titleMedium)
                        Text(action.description, style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = { runOne(action) },
                            enabled = !busy && bridge.isInstalled(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (busy) "Busy" else action.title)
                        }
                    }
                }
            }

            ConsolePanel(
                text = output,
                title = "Installer Console",
                minHeightDp = 220,
            )
        }
    }
}
