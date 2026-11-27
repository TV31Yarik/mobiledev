package ua.kpi.practical_3.composables

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Зображення вітрової турбіни з ресурсів (res/drawable спільного модуля). */
@Composable
fun TurbineImage(size: Dp = 140.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = ua.kpi.core.R.drawable.ic_wind_turbine),
        contentDescription = "Вітрова турбіна",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
    )
}
