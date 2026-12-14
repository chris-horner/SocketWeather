package codes.chrishorner.socketweather.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import codes.chrishorner.socketweather.R
import codes.chrishorner.socketweather.data.LocationSelection.FollowMe
import codes.chrishorner.socketweather.data.LocationSelection.None
import codes.chrishorner.socketweather.data.LocationSelection.Static
import codes.chrishorner.socketweather.home.HomeEvent.DeleteLocation

@Composable
fun LocationSwitcher(
  visible: Boolean,
  currentLocation: LocationEntry,
  savedLocations: List<LocationEntry>,
  onDismissRequest: () -> Unit,
  onEvent: (HomeEvent) -> Unit,
) {
  val transition = updateVisibilityTransition(visible)

  BackHandler(enabled = transition.currentlyVisible) {
    onDismissRequest()
  }

  if (transition.currentlyVisible) {
    Box {
      // Render scrim behind card.
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clickable(
            // Disable touch ripple.
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { onDismissRequest() }
          .alpha(transition.scrimAlpha)
          .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f))
      )

      Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier
          .systemBarsPadding()
          .padding(horizontal = 8.dp)
          .fillMaxWidth()
          .wrapContentHeight()
          .graphicsLayer {
            scaleX = transition.cardScale
            scaleY = transition.cardScale
            alpha = transition.cardAlpha
            transformOrigin = TransformOrigin(0.5f, 0.1f)
          }
      ) {
        LocationSwitcherContent(currentLocation, savedLocations, onDismissRequest, onEvent)
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LocationSwitcherContent(
  currentLocation: LocationEntry,
  savedLocations: List<LocationEntry>,
  onDismissRequest: () -> Unit,
  onEvent: (HomeEvent) -> Unit
) {
  Column(
    modifier = Modifier.animateContentSize()
  ) {

    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .heightIn(min = 64.dp)
        .clickable { onDismissRequest() },
    ) {
      Icon(
        Icons.Rounded.CheckCircleOutline,
        contentDescription = null,
        modifier = Modifier.padding(horizontal = 20.dp)
      )
      Column {
        Text(currentLocation.title, style = MaterialTheme.typography.titleLarge)
        Text(currentLocation.subtitle, style = MaterialTheme.typography.titleSmall)
      }
      Spacer(modifier = Modifier.weight(1f))
      Icon(
        Icons.Rounded.ArrowDropUp,
        contentDescription = null,
        Modifier.padding(horizontal = 16.dp)
      )
    }

    Divider()

    LazyColumn(
      modifier = Modifier.animateContentSize()
    ) {
      items(
        items = savedLocations,
        key = { it.lazyListKey },
      ) { item ->
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = spring())
            .clickable { onEvent(HomeEvent.SwitchLocation(item.selection)) },
        ) {
          if (item.showTrackingIcon) {
            Icon(
              imageVector = Icons.Rounded.MyLocation,
              contentDescription = null,
              Modifier.padding(horizontal = 20.dp)
            )
          } else {
            Spacer(modifier = Modifier.width(64.dp))
          }
          Column {
            Text(item.title, style = MaterialTheme.typography.titleLarge)
            Text(item.subtitle, style = MaterialTheme.typography.titleSmall)
          }
          Spacer(modifier = Modifier.weight(1f))
          IconButton(
            onClick = { onEvent(DeleteLocation(item.selection)) },
            modifier = Modifier.size(56.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.Delete,
              contentDescription = stringResource(id = R.string.home_deleteLocationDesc)
            )
          }
        }
      }
    }

    Divider()

    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .fillMaxWidth()
        .height(64.dp)
        .clickable { onEvent(HomeEvent.AddLocation) },
    ) {
      Icon(
        Icons.Rounded.Add,
        contentDescription = null,
        modifier = Modifier.padding(horizontal = 20.dp)
      )
      Text(stringResource(R.string.switchLocation_add), style = MaterialTheme.typography.labelLarge)
    }
  }
}

private const val CardEnterDurationMs = 120
private const val CardExitDurationMs = 75
private const val ScrimEnterDurationMs = 250
private const val ScrimExitDurationMs = 75

private class TransitionData(
  currentlyVisible: State<Boolean>,
  cardScale: State<Float>,
  cardAlpha: State<Float>,
  scrimAlpha: State<Float>,
) {
  val currentlyVisible by currentlyVisible
  val cardScale by cardScale
  val cardAlpha by cardAlpha
  val scrimAlpha by scrimAlpha
}

@Composable
private fun updateVisibilityTransition(visible: Boolean): TransitionData {

  val visibilityState = remember { MutableTransitionState(initialState = false) }
  visibilityState.targetState = visible
  val currentlyVisible = remember { derivedStateOf { visibilityState.targetState || visibilityState.currentState } }
  val transition = updateTransition(visibilityState, label = "LocationChooser")

  val cardScale = transition.animateFloat(
    label = "LocationChooser.cardScale",
    transitionSpec = {
      if (false isTransitioningTo true) {
        tween(durationMillis = CardEnterDurationMs, easing = LinearOutSlowInEasing)
      } else {
        tween(durationMillis = CardExitDurationMs, easing = FastOutLinearInEasing)
      }
    }
  ) { cardVisible ->
    if (cardVisible) 1f else 0.8f
  }

  val cardAlpha = transition.animateFloat(
    label = "LocationChooser.cardAlpha",
    transitionSpec = {
      if (false isTransitioningTo true) {
        tween(durationMillis = CardEnterDurationMs)
      } else {
        tween(durationMillis = CardExitDurationMs)
      }
    }
  ) { cardVisible ->
    if (cardVisible) 1f else 0f
  }

  val scrimAlpha = transition.animateFloat(
    label = "LocationChooser.scrimAlpha",
    transitionSpec = {
      if (false isTransitioningTo true) {
        tween(durationMillis = ScrimEnterDurationMs)
      } else {
        tween(durationMillis = ScrimExitDurationMs)
      }
    }
  ) { scrimVisible ->
    if (scrimVisible) 1f else 0f
  }

  return remember(transition) { TransitionData(currentlyVisible, cardScale, cardAlpha, scrimAlpha) }
}

private val LocationEntry.lazyListKey: String
  get() = when (selection) {
    FollowMe -> "follow_me"
    None -> "none"
    is Static -> selection.location.id
  }
