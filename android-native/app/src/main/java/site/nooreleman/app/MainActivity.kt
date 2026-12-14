package site.nooreleman.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import site.nooreleman.app.ui.navigation.NoorApp
import site.nooreleman.app.ui.theme.NoorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // الشاشة بتمتد ورا أشرطة النظام، والمساحات بتتعالج في الكومبوزبل.
        enableEdgeToEdge()
        setContent {
            NoorTheme {
                NoorApp()
            }
        }
    }
}
