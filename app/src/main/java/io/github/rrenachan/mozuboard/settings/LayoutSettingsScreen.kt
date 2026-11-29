package io.github.rrenachan.mozuboard.settings

import android.content.Context
import android.content.Intent
import android.widget.ImageView
import androidx.compose.ui.viewinterop.AndroidView
import io.github.rrenachan.mozuboard.keyboard.Keyboard.KeyboardSpecification
import io.github.rrenachan.mozuboard.preference.KeyboardPreviewDrawable
import io.github.rrenachan.mozuboard.preference.PreferenceUtil
import io.github.rrenachan.mozuboard.view.SkinType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import io.github.rrenachan.mozuboard.R
import io.github.rrenachan.mozuboard.preference.ClientSidePreference.KeyboardLayout
import io.github.rrenachan.mozuboard.preference.MozcSoftwareKeyboardAdvancedPreferenceActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutSettingsScreen(onBack: () -> Unit) {
  val context = LocalContext.current
  val key = "pref_current_keyboard_layout_key"
  var selected by remember {
    mutableStateOf(
      prefs(context).getString(key, KeyboardLayout.O24.name) ?: KeyboardLayout.O24.name
    )
  }
  val items = listOf(
    KeyboardLayout.O24 to "O24 — 大西レイアウト",
    KeyboardLayout.QWERTY to "QWERTY",
    KeyboardLayout.TWELVE_KEYS to "12キー",
    KeyboardLayout.GODAN to "五段",
  )
  val specForPreview = when (KeyboardLayout.valueOf(selected)) {
    KeyboardLayout.O24 -> KeyboardSpecification.O24_KANA
    KeyboardLayout.QWERTY -> KeyboardSpecification.QWERTY_KANA
    KeyboardLayout.TWELVE_KEYS -> KeyboardSpecification.TWELVE_KEY_TOGGLE_FLICK_KANA
    KeyboardLayout.GODAN -> KeyboardSpecification.GODAN_KANA
  }
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("キーボードの配列") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(
              painter = painterResource(R.drawable.ic_arrow_back),
              contentDescription = "戻る",
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
          titleContentColor = MaterialTheme.colorScheme.onSurface,
        ),
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item { Spacer(Modifier.height(4.dp)) }
      item {
        Column {
          SectionTitle("プレビュー")
          GroupCard {
            Box(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              contentAlignment = Alignment.Center,
            ) {
              AndroidView(
              factory = { ctx ->
                ImageView(ctx).apply {
                  scaleType = ImageView.ScaleType.FIT_CENTER
                  adjustViewBounds = true
                  // Drawable の bounds が空だと draw() が早期 return するので、
                  // レイアウト後に明示的に bounds を設定する。
                  post {
                    val d = drawable ?: return@post
                    if (width > 0 && height > 0) {
                      d.setBounds(0, 0, width, height)
                      invalidate()
                    }
                  }
                }
              },
              update = { view ->
                // 旧プレビューと同じく、設定のスキン種別から skin を渡す。
                // フォールバック skin のままだと、ダークテーマで見えないことがある。
                val skinType = PreferenceUtil.getEnum(
                  prefs(context),
                  view.resources.getString(R.string.pref_skin_type_key),
                  SkinType::class.java,
                  SkinType.valueOf(view.resources.getString(R.string.pref_skin_type_default)),
                )
                val drawable = KeyboardPreviewDrawable(
                  view.resources,
                  KeyboardLayout.valueOf(selected),
                  specForPreview,
                ).apply { setSkin(skinType.getSkin(view.resources)) }
                view.setImageDrawable(drawable)
                view.post {
                  if (view.width > 0 && view.height > 0) {
                    drawable.setBounds(0, 0, view.width, view.height)
                    view.invalidate()
                  }
                }
              },
              // カードの横幅いっぱいに広げる。縦は 480:348 の比率で合わせる。
              modifier = Modifier.fillMaxWidth().height(232.dp),
              )
            }
          }
        }
      }
      item {
        Column {
          SectionTitle("配列を選ぶ")
          GroupCard {
            // 配列が増えても、ここだけスクロールできるようにする。
            // 外側の画面はそのままスクロールできる。
            LazyColumn(
              modifier = Modifier.fillMaxWidth().height(240.dp).selectableGroup(),
            ) {
              itemsIndexed(items) { index, (layout, label) ->
                Column {
                  if (index > 0) GroupDivider()
                  Row(
                  Modifier.fillMaxWidth().selectable(
                    selected = selected == layout.name,
                    onClick = {
                      selected = layout.name
                      // ClientSidePreference は向きごとに縦/横のキーを見るので、
                      // current だけでなく portrait / landscape も一緒に書き換える。
                      // 旧 KeyboardLayoutPreference も同じ同期をしていた。
                      prefs(context).edit()
                        .putString(key, layout.name)
                        .putString(PreferenceUtil.PREF_PORTRAIT_KEYBOARD_LAYOUT_KEY, layout.name)
                        .putString(PreferenceUtil.PREF_LANDSCAPE_KEYBOARD_LAYOUT_KEY, layout.name)
                        .apply()
                    },
                    role = Role.RadioButton,
                  ).padding(horizontal = 16.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                  )
                  RadioButton(
                    selected = selected == layout.name,
                    onClick = {
                      selected = layout.name
                      // ClientSidePreference は向きごとに縦/横のキーを見るので、
                      // current だけでなく portrait / landscape も一緒に書き換える。
                      // 旧 KeyboardLayoutPreference も同じ同期をしていた。
                      prefs(context).edit()
                        .putString(key, layout.name)
                        .putString(PreferenceUtil.PREF_PORTRAIT_KEYBOARD_LAYOUT_KEY, layout.name)
                        .putString(PreferenceUtil.PREF_LANDSCAPE_KEYBOARD_LAYOUT_KEY, layout.name)
                        .apply()
                    },
                  )
                  }
                }
              }
            }
          }
        }
      }
      item {
        Column {
          SectionTitle("配列を追加する")
          GroupCard {
            ClickRow("配列を追加する", "カスタム配列の作成、キーの入れ替えなど（準備中）") {
              /* TODO: 配列の追加・編集機能 */
            }
          }
        }
      }
      item {
        Column {
          SectionTitle("詳細設定")
          GroupCard {
            ClickRow("キーボードの詳細設定", null) {
              context.startActivity(
                Intent(context, MozcSoftwareKeyboardAdvancedPreferenceActivity::class.java)
              )
            }
          }
        }
      }
      item { Spacer(Modifier.height(16.dp)) }
    }
  }
}

