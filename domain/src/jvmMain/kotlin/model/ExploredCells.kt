package model

/** The centres of the cells that a path search has looked at. They are collected only when somebody needs them. */
class ExploredCells(collect: () -> List<Point>) {
    val centres: List<Point> by lazy(collect)
}
