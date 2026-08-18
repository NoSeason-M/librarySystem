import { createApp } from 'vue'
import './style.css'
import App from './App.vue'
import router from './router'
import { vPerm } from './directives/permission'

const app = createApp(App)
app.directive('perm', vPerm)
app.use(router)
app.mount('#app')
