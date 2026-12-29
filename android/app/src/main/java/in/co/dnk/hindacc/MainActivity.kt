package `in`.co.dnk.hindacc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import `in`.co.dnk.hindacc.ui.HindAccApp
import `in`.co.dnk.hindacc.ui.HindAccViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: HindAccViewModel = viewModel()
            HindAccApp(vm)
        }
    }
}
