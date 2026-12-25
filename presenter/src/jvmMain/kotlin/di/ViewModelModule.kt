package di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import ui.MainWindow
import viewModel.SimulatorViewModel

internal fun viewModelModule() = module {
    singleOf(::SimulatorViewModel)
    singleOf(::MainWindow)
}
