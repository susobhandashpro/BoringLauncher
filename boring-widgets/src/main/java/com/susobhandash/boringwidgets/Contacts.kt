package com.susobhandash.boringwidgets

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

private const val PREF_CONTACTS = "priority_contacts_v1"

private val contactPalette = intArrayOf(
    0xFF73B4FF.toInt(),
    0xFF70DBB9.toInt(),
    0xFFFFAC82.toInt(),
    0xFFC2A6FF.toInt(),
    0xFFFF8DB0.toInt(),
    0xFFD71921.toInt()
)

internal object ContactsAvatarArt {
    fun draw(context: Context, entry: PriorityContactEntry, style: WidgetStyle): Bitmap {
        val sizePx = 96
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val accent = contactPalette[entry.accentIndex.coerceIn(0, contactPalette.lastIndex)]
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (accent and 0x00FFFFFF) or 0x38000000
        }
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            this.style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - 4f, bg)
        canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - 4f, ring)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.ink
            textAlign = Paint.Align.CENTER
            textSize = 34f
            isFakeBoldText = true
        }
        val fm = textPaint.fontMetrics
        val baseline = sizePx / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(entry.initials, sizePx / 2f, baseline, textPaint)
        return bmp
    }
}

class ContactsProvider : LabProvider() {
    private fun canDirectCall(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

    private fun actionPendingIntent(
        context: Context,
        id: Int,
        slot: Int,
        suffix: Int,
        intent: Intent
    ): PendingIntent = PendingIntent.getActivity(
        context,
        id * 100 + slot * 10 + suffix,
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun buildCallIntent(context: Context, phone: String, directCall: Boolean): Intent {
        val action = if (directCall && canDirectCall(context)) Intent.ACTION_CALL else Intent.ACTION_DIAL
        return Intent(action, Uri.parse("tel:${Uri.encode(phone)}"))
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val style = widgetStyle(context, id)
        val state = prefs(context, id)
        val isPreview = context is PreviewContext
        val cfg = if (isPreview && id <= 0) {
            PriorityContactsConfig(
                contacts = listOf(
                    PriorityContactEntry("p1", "Maya Lin", "+15550142", "maya@example.com", "Family", 0),
                    PriorityContactEntry("p2", "Sam Rao", "+15550199", "", "Work", 1)
                )
            )
        } else {
            PriorityContactsConfig.decode(state.getString(PREF_CONTACTS, null))
        }
        val manageTap = activityTap(context, id, ContactsActivity::class.java, requestSalt = 71)

        fun buildVariant(fallbackW: Float, fallbackH: Float): RemoteViews {
            val wDp = if (isPreview) fallbackW else style.targetWidthDp.coerceAtLeast(fallbackW * 0.8f)
            val hDp = if (isPreview) fallbackH else style.targetHeightDp.coerceAtLeast(fallbackH * 0.8f)
            val mini = wDp < 120f || hDp < 84f
            val rv = dayCard(
                context = context,
                id = id,
                style = style,
                layout = R.layout.widget_contacts,
                title = if (mini) "Contacts" else "Priority Contacts",
                titleSizeSp = if (mini) 13f else 15f,
                widthDp = wDp,
                heightDp = hDp
            )
            rv.setViewVisibility(R.id.contacts_header, if (mini && hDp < 72f) View.GONE else View.VISIBLE)
            rv.setOnClickPendingIntent(R.id.day_title, manageTap)
            rv.bgTint(R.id.contacts_add, style.badgeContainer)
            style.setFontText(
                rv = rv,
                imgViewId = R.id.contacts_add,
                text = if (mini) "＋" else "＋ Edit",
                role = FontRole.BODY,
                color = style.accent,
                sizeSp = 11.5f,
                maxWidthDp = 68,
                bold = true,
                contentDescription = "Manage priority contacts"
            )
            rv.setOnClickPendingIntent(R.id.contacts_add, manageTap)
            rv.setViewVisibility(R.id.contacts_add, if (mini && hDp < 72f) View.GONE else View.VISIBLE)

            rv.removeAllViews(R.id.contacts_rows)
            if (cfg.contacts.isEmpty()) {
                rv.setViewVisibility(R.id.contacts_rows, View.GONE)
                rv.setViewVisibility(R.id.contacts_empty, View.VISIBLE)
                rv.setTextViewText(R.id.contacts_empty, style.type("Tap ＋ Edit to add people"))
                rv.setTextColor(R.id.contacts_empty, style.secondary)
                rv.setOnClickPendingIntent(R.id.contacts_empty, manageTap)
                return rv
            }

            rv.setViewVisibility(R.id.contacts_empty, View.GONE)
            rv.setViewVisibility(R.id.contacts_rows, View.VISIBLE)
            val maxVisible = when {
                mini -> 1
                hDp < 150f -> 2
                hDp < 230f -> 3
                else -> 5
            }
            cfg.contacts.take(maxVisible).forEachIndexed { idx, entry ->
                val row = RemoteViews(context.packageName, R.layout.widget_contacts_row)
                row.bgTint(R.id.contact_row_card, style.rowContainer)
                row.setImageViewBitmap(R.id.contact_avatar, ContactsAvatarArt.draw(context, entry, style))
                val nameWidth = (wDp.toInt() - (if (mini) 64 else 148)).coerceIn(54, 170)
                style.setFontText(
                    rv = row,
                    imgViewId = R.id.contact_name,
                    text = entry.name,
                    role = FontRole.DISPLAY,
                    color = style.ink,
                    sizeSp = if (mini) 12.5f else 13.5f,
                    maxWidthDp = nameWidth,
                    bold = true,
                    contentDescription = entry.name
                )
                val showBadge = !mini && entry.badge.isNotBlank()
                row.setViewVisibility(R.id.contact_badge, if (showBadge) View.VISIBLE else View.GONE)
                if (showBadge) {
                    style.setFontText(
                        rv = row,
                        imgViewId = R.id.contact_badge,
                        text = entry.badge,
                        role = FontRole.BODY,
                        color = style.secondary,
                        sizeSp = 10.5f,
                        maxWidthDp = nameWidth,
                        bold = false
                    )
                }

                val hasPhone = entry.phone.isNotBlank()
                val hasEmail = entry.email.isNotBlank()

                val primaryIntent = when {
                    hasPhone -> buildCallIntent(context, entry.phone, cfg.directCall)
                    hasEmail -> Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(entry.email)}"))
                    else -> Intent(context, ContactsActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                row.setOnClickPendingIntent(
                    R.id.contact_row_card,
                    actionPendingIntent(context, id, idx, 0, primaryIntent)
                )

                row.setViewVisibility(R.id.contact_call_btn, if (!mini && hasPhone) View.VISIBLE else View.GONE)
                if (!mini && hasPhone) {
                    row.bgTint(R.id.contact_call_btn, style.badgeContainer)
                    row.tint(R.id.contact_call_btn, style.accent)
                    row.setOnClickPendingIntent(
                        R.id.contact_call_btn,
                        actionPendingIntent(context, id, idx, 1, buildCallIntent(context, entry.phone, cfg.directCall))
                    )
                }

                row.setViewVisibility(R.id.contact_sms_btn, if (!mini && hasPhone) View.VISIBLE else View.GONE)
                if (!mini && hasPhone) {
                    row.bgTint(R.id.contact_sms_btn, style.badgeContainer)
                    row.tint(R.id.contact_sms_btn, style.ink)
                    row.setOnClickPendingIntent(
                        R.id.contact_sms_btn,
                        actionPendingIntent(
                            context, id, idx, 2,
                            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(entry.phone)}"))
                        )
                    )
                }

                row.setViewVisibility(R.id.contact_mail_btn, if (!mini && hasEmail) View.VISIBLE else View.GONE)
                if (!mini && hasEmail) {
                    row.bgTint(R.id.contact_mail_btn, style.badgeContainer)
                    row.tint(R.id.contact_mail_btn, style.ink)
                    row.setOnClickPendingIntent(
                        R.id.contact_mail_btn,
                        actionPendingIntent(
                            context, id, idx, 3,
                            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(entry.email)}"))
                        )
                    )
                }

                rv.addView(R.id.contacts_rows, row)
            }
            return rv
        }

        return style.variants(
            mapOf(
                SizeF(56f, 56f) to buildVariant(68f, 68f),
                SizeF(130f, 96f) to buildVariant(176f, 124f),
                SizeF(220f, 170f) to buildVariant(250f, 200f)
            )
        )
    }
}

class ContactsActivity : ComponentActivity() {
    private val id by lazy { intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) }
    private val manager by lazy { AppWidgetManager.getInstance(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (id <= 0 || manager.getAppWidgetInfo(id)?.provider != ComponentName(this, ContactsProvider::class.java)) {
            finish()
            return
        }
        val state = ContactsProvider().prefs(this, id)
        val appearance = WidgetThemeDefaults.readOrSeed(this, state)

        setContent {
            var config by remember { mutableStateOf(PriorityContactsConfig.decode(state.getString(PREF_CONTACTS, null))) }
            var nameDraft by remember { mutableStateOf("") }
            var phoneDraft by remember { mutableStateOf("") }
            var emailDraft by remember { mutableStateOf("") }
            var badgeDraft by remember { mutableStateOf("") }
            var editingContact by remember { mutableStateOf<PriorityContactEntry?>(null) }

            fun save(next: PriorityContactsConfig) {
                config = next
                state.edit().putString(PREF_CONTACTS, next.encode()).apply()
                refresh(this, ContactsProvider::class.java)
            }

            val contactPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val uri = result.data?.data ?: return@rememberLauncherForActivityResult
                runCatching {
                    contentResolver.query(
                        uri,
                        arrayOf(
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER
                        ),
                        null,
                        null,
                        null
                    )?.use { c ->
                        if (c.moveToFirst()) {
                            nameDraft = c.getString(0).orEmpty()
                            phoneDraft = c.getString(1).orEmpty()
                        }
                    }
                }
            }

            val callPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                save(config.copy(directCall = granted))
                if (!granted) {
                    Toast.makeText(this, "Using safe Dial screen on tap instead.", Toast.LENGTH_SHORT).show()
                }
            }

            BoringWidgetsTheme(
                look = appearance.theme,
                polarity = appearance.polarity,
                fontPreset = appearance.fontPreset,
                neonAccentArgb = appearance.accent
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { finish() }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                            }
                            Text(
                                text = "Priority Contacts",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                startActivity(
                                    Intent(this@ContactsActivity, AppearanceActivity::class.java)
                                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                                )
                            }) {
                                Icon(Icons.Outlined.Palette, contentDescription = "Appearance")
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Add person (up to 6)", style = MaterialTheme.typography.titleSmall)
                                    OutlinedButton(onClick = {
                                        val pick = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                                        runCatching { contactPicker.launch(pick) }.onFailure {
                                            Toast.makeText(this@ContactsActivity, "Enter name & number below", Toast.LENGTH_SHORT).show()
                                        }
                                    }) {
                                        Icon(Icons.Outlined.Contacts, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(" Pick")
                                    }
                                }
                                OutlinedTextField(value = nameDraft, onValueChange = { nameDraft = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = phoneDraft, onValueChange = { phoneDraft = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = badgeDraft, onValueChange = { badgeDraft = it }, label = { Text("Label") }, singleLine = true, modifier = Modifier.weight(0.75f))
                                }
                                OutlinedTextField(value = emailDraft, onValueChange = { emailDraft = it }, label = { Text("Email (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(
                                    enabled = nameDraft.isNotBlank() && (phoneDraft.isNotBlank() || emailDraft.isNotBlank()),
                                    onClick = {
                                        save(config.addOrUpdate(nameDraft, phoneDraft, emailDraft, badgeDraft))
                                        nameDraft = ""
                                        phoneDraft = ""
                                        emailDraft = ""
                                        badgeDraft = ""
                                    }
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(" Add contact")
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("1-tap direct call", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Off opens the dialer; On places the call immediately.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = config.directCall,
                                    onCheckedChange = { enable ->
                                        if (enable && ContextCompat.checkSelfPermission(this@ContactsActivity, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                                            callPermLauncher.launch(Manifest.permission.CALL_PHONE)
                                        } else {
                                            save(config.copy(directCall = enable))
                                        }
                                    }
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(config.contacts, key = { it.id }) { contact ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingContact = contact }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .let { m ->
                                                    val c = Color(contactPalette[contact.accentIndex.coerceIn(0, contactPalette.lastIndex)])
                                                    m.background(c.copy(alpha = 0.25f))
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(contact.initials, fontWeight = FontWeight.Bold)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(contact.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = listOfNotNull(
                                                    contact.phone.takeIf { it.isNotBlank() },
                                                    contact.email.takeIf { it.isNotBlank() },
                                                    contact.badge.takeIf { it.isNotBlank() }
                                                ).joinToString(" · "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { save(config.removeContact(contact.id)) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                editingContact?.let { edit ->
                    var eName by remember(edit.id) { mutableStateOf(edit.name) }
                    var ePhone by remember(edit.id) { mutableStateOf(edit.phone) }
                    var eEmail by remember(edit.id) { mutableStateOf(edit.email) }
                    var eBadge by remember(edit.id) { mutableStateOf(edit.badge) }
                    AlertDialog(
                        onDismissRequest = { editingContact = null },
                        title = { Text("Edit contact") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = eName, onValueChange = { eName = it }, label = { Text("Name") })
                                OutlinedTextField(value = ePhone, onValueChange = { ePhone = it }, label = { Text("Phone") })
                                OutlinedTextField(value = eEmail, onValueChange = { eEmail = it }, label = { Text("Email") })
                                OutlinedTextField(value = eBadge, onValueChange = { eBadge = it }, label = { Text("Label") })
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                save(config.addOrUpdate(eName, ePhone, eEmail, eBadge, existingId = edit.id))
                                editingContact = null
                            }) { Text("Save") }
                        },
                        dismissButton = {
                            TextButton(onClick = { editingContact = null }) { Text("Cancel") }
                        }
                    )
                }
            }
        }
    }
}
