import '@fontsource-variable/onest'
import { QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import { App } from './App'
import { queryClient } from './api'
import { Toaster } from './components/Toast'
import './styles.css'
import { getTheme, setTheme } from './theme'

setTheme(getTheme())

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <BrowserRouter><App /></BrowserRouter>
      <Toaster />
    </QueryClientProvider>
  </StrictMode>,
)
