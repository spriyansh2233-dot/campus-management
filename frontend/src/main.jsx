import {createRoot} from 'react-dom/client'
import {BrowserRouter} from 'react-router-dom'
import '@fontsource-variable/manrope'
import './style.css'
import {AuthProvider} from './context/AuthContext'
import App from './App'
createRoot(document.getElementById('root')).render(<BrowserRouter><AuthProvider><App/></AuthProvider></BrowserRouter>)
