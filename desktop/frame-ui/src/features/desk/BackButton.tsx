import { useContext } from 'react'
import { ChevronLeft } from 'lucide-react'
import { pageTitle, TabIdCtx, useDesk, type Page } from './store'
import { Button } from './ui/button'
import { cn } from './cn'

/**
 * «Назад»: возвращает на страницу, с которой пришли в этой вкладке (главная, каталог, мои списки, другой тайтл…).
 * Если истории нет (например, страница открыта в новой вкладке), ведёт на fallback.
 */
export function BackButton({ fallback, className }: { fallback: Page; className?: string }) {
  const { back, prevPage } = useDesk()
  const tabId = useContext(TabIdCtx)
  const label = pageTitle(prevPage(tabId) ?? fallback)
  return (
    <Button variant="ghost" size="sm" title="Назад" onClick={() => back(fallback)} className={cn('h-6 max-w-full p-0 text-muted-foreground hover:bg-transparent hover:text-foreground', className)}>
      <ChevronLeft />Назад<span className="min-w-0 truncate opacity-70">· {label}</span>
    </Button>
  )
}
