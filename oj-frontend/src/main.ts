import { createApp } from 'vue';
import { createPinia } from 'pinia';
import App from './App.vue';
import router from './router';
import { setPinia, setRouter } from './utils/request';
import './styles/global.css';

const app = createApp(App);
const pinia = createPinia();

app.use(pinia);
app.use(router);

// Provide pinia & router refs to axios interceptors (avoid useUserStore outside setup)
setPinia(pinia);
setRouter(router);

app.mount('#app');
