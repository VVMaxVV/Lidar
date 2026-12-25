package di

import org.koin.dsl.module
import ui.MainWindow
import viewModel.SimulatorViewModel

internal val viewModelModule = module {
    single { MainWindow() }
    single {
        SimulatorViewModel(
            get(), get(), get(), get(), get(), get(), get(), get(),
            get(), get(), get(), get(), get(), get(), get(),
        )
    }
}
