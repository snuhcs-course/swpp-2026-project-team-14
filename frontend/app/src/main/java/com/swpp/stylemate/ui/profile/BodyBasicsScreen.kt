// AI-generated with Claude Code (Claude Opus 5.5), 2026-11-30, reviewed by Dongkun Moon
package com.swpp.stylemate.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.swpp.stylemate.data.Gender
import com.swpp.stylemate.ui.components.ScreenScaffold
import com.swpp.stylemate.ui.theme.StyleMateTheme

/**
 * First step of body analysis (issue #129): gender, height and weight before the photos. The server
 * uses them to scale the photos and to estimate what loose clothing hides, so all three are needed;
 * without the weight, circumference estimates are about three times less accurate.
 */
@Composable
fun BodyBasicsScreen(
    state: SetupState,
    onHeight: (String) -> Unit,
    onWeight: (String) -> Unit,
    onGender: (Gender) -> Unit,
    onNext: () -> Unit,
    onBack: (() -> Unit)? = null,
    topBar: (@Composable () -> Unit)? = null,
) {
    ScreenScaffold(
        title = "체형 분석",
        onBack = onBack,
        primaryLabel = "다음",
        primaryEnabled = state.basicsComplete,
        onPrimary = onNext,
        topBar = topBar,
        modifier = Modifier.imePadding(),
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OnboardingTitle("기본 정보를 알려주세요")
                Text("사진만으로는 옷에 가려진 몸을 알 수 없어서, 키와 몸무게로 치수를 함께 계산해요.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("성별", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(Gender.FEMALE, Gender.MALE).forEach { gender ->
                        GenderOption(gender, selected = state.gender == gender, onClick = { onGender(gender) },
                            modifier = Modifier.weight(1f))
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("키와 몸무게", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BasicsField(state.heightText, onHeight, "키", "cm", state.heightError, "100~220",
                        ImeAction.Next, Modifier.weight(1f))
                    BasicsField(state.weightText, onWeight, "몸무게", "kg", state.weightError, "30~200",
                        ImeAction.Done, Modifier.weight(1f))
                }
            }
            OnboardingNote("입력한 정보는 내 계정에만 저장되고, MY에서 언제든 바꿀 수 있어요.")
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun GenderOption(gender: Gender, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        selected = selected,
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.semantics { this.selected = selected; role = Role.RadioButton },
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(gender.label, style = MaterialTheme.typography.bodyLarge)
            SelectionMark(selected)
        }
    }
}

@Composable
private fun BasicsField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unit: String,
    isError: Boolean,
    range: String,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        suffix = { Text(unit) },
        isError = isError,
        singleLine = true,
        supportingText = { Text(if (isError) "$range 사이로 입력해 주세요" else "$range $unit") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier,
    )
}

@Composable
private fun OnboardingNote(text: String) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Text(text, Modifier.padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Preview(showBackground = true)
@Composable
private fun BodyBasicsPreview() {
    StyleMateTheme {
        BodyBasicsScreen(SetupState(gender = Gender.FEMALE, heightText = "158", weightText = ""), {}, {}, {}, {})
    }
}
