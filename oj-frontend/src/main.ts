import { createApp } from 'vue';
import { createPinia } from 'pinia';
import App from './App.vue';
import router from './router';
import { useUserStore } from './store/user';
import { setPinia, setRouter, setUnauthorizedHandler } from './utils/request';
import './styles/global.css';

const app = createApp(App);
const pinia = createPinia();

app.use(pinia);
app.use(router);

// Provide pinia & router refs to axios interceptors (avoid useUserStore outside setup)
setPinia(pinia);
setRouter(router);
setUnauthorizedHandler(() => useUserStore(pinia).logout());

app.mount('#app');
