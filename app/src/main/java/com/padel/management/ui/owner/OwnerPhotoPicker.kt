package com.padel.management.ui.owner

import androidx.core.view.isVisible
import com.padel.management.databinding.ViewOwnerPhotoPickerBinding
import com.padel.management.ui.Photos

/** Wires the shared photo area: tap to choose, preview, change and remove. */
fun ViewOwnerPhotoPickerBinding.setUp(onChoose: () -> Unit, onRemove: () -> Unit) {
    cardPhoto.setOnClickListener { onChoose() }
    btnChangePhoto.setOnClickListener { onChoose() }
    btnRemovePhoto.setOnClickListener { onRemove() }
}

// Shows the photo, or the "Add a photo" area when there is none.
fun ViewOwnerPhotoPickerBinding.showPhoto(imageUrl: String) {
    Photos.show(imageUrl, ivPhoto, groupNoPhoto)
    groupPhotoActions.isVisible = imageUrl.isNotBlank()
}
