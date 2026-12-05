package com.berryqin

import android.content.ContentResolver
import android.provider.ContactsContract

class ContactsRepository(private val resolver: ContentResolver) {
    fun loadPhoneContacts(): List<ContactEntry> {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val result = mutableListOf<ContactEntry>()
        val seen = HashSet<String>()

        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC"
        )?.use { cursor ->
            val nameColumn = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberColumn = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

            if (nameColumn >= 0 && numberColumn >= 0) {
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameColumn)?.trim().orEmpty()
                    val number = cursor.getString(numberColumn)?.trim().orEmpty()
                    if (name.isNotEmpty() && number.isNotEmpty() && seen.add("$name|$number")) {
                        result.add(ContactEntry(name, number))
                    }
                }
            }
        }
        return result
    }
}
