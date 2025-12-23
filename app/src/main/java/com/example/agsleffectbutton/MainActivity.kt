package com.example.agsleffectbutton

import android.graphics.RuntimeShader
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.agsleffectbutton.ui.theme.AGSLEffectButtonTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AGSLEffectButtonTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                        AgslParticleScreen()
                }
            }
        }
    }
}


// 修正ポイント: ループの終了条件を直接数値(40.0)にしました
const val PARTICLE_SHADER = """
    uniform float2 iResolution;
    uniform float iTime;
    uniform float2 iClickPos;

    float hash(float n) {
        return fract(sin(n) * 43758.5453123);
    }

    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - iClickPos) / iResolution.y;
        
        half3 finalColor = half3(0.0);
        float totalAlpha = 0.0;

        // エラー修正: 終了条件を変数ではなく「40.0」という定数に直接書き換え
        for (float i = 0.0; i < 40.0; i++) {
            float angle = hash(i * 123.45) * 6.28318;
            float speed = hash(i * 456.78) * 0.7 + 0.2;
            
            float2 dir = float2(cos(angle), sin(angle));
            
            float2 pos = dir * speed * iTime;
            pos.y += iTime * iTime * 0.5; // 重力
            
            float dist = length(uv - pos);
            float size = 0.015 * (1.0 - iTime);
            
            if (dist < size) {
                float intensity = pow(1.0 - (dist / size), 2.0);
                half3 pColor = half3(hash(i + 0.1), hash(i + 0.2), 1.0);
                finalColor += pColor * intensity;
                totalAlpha += intensity;
            }
        }

        float fade = clamp(1.0 - iTime, 0.0, 1.0);
        totalAlpha = clamp(totalAlpha, 0.0, 1.0) * fade;
        
        return half4(finalColor * totalAlpha, totalAlpha);
    }
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun AgslParticleScreen() {
    val scope = rememberCoroutineScope()
    val shader = remember { RuntimeShader(PARTICLE_SHADER) }
    val timeAnim = remember { Animatable(0f) }
    var clickPos by remember { mutableStateOf(Offset.Zero) }

    // 1. 画面全体を覆うBoxで描画とタッチ入力を管理
    Box(
        modifier = Modifier
            .fillMaxSize()
            // PointerEventPass.Initial を使って、Buttonにイベントが届く前に座標を抜く
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull()
                        if (change != null && change.pressed) {
                            clickPos = change.position
                        }
                    }
                }
            }
            .drawWithCache {
                shader.setFloatUniform("iResolution", size.width, size.height)
                shader.setFloatUniform("iTime", timeAnim.value)
                shader.setFloatUniform("iClickPos", clickPos.x, clickPos.y)

                onDrawWithContent {
                    drawContent() // 背景やボタンを描画

                    if (timeAnim.value > 0f && timeAnim.value < 1f) {
                        // 2. 画面全体に対してシェーダーを描画
                        drawRect(
                            brush = ShaderBrush(shader),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // 3. ボタン本体
        Button(
            onClick = {
                scope.launch {
                    timeAnim.snapTo(0f)
                    timeAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(1200, easing = LinearOutSlowInEasing)
                    )
                }
            }
        ) {
            Text("エフェクトを発動！")
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    AGSLEffectButtonTheme {
        Greeting("Android")
    }
}