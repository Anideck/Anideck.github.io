import { createContext, useContext } from 'react'

/** Выпадающие списки, диалоги и подсказки рендерятся порталом. Тема десктопа задана на корне `.desk`, а не на :root,
 *  поэтому порталы должны жить внутри него: корень кладёт сюда свой DOM-узел. */
export const PortalRoot = createContext<HTMLElement | null>(null)
export const usePortalRoot = () => useContext(PortalRoot) ?? undefined

/** Колонка справа от страницы для панели фильтров (см. FilterLayout). Нет колонки (тесты, другое место): панель остаётся оверлеем поверх окна. */
export const FilterSlot = createContext<HTMLElement | null>(null)
export const useFilterSlot = () => useContext(FilterSlot) ?? undefined
