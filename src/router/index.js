import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/', name: 'dashboard', component: () => import('../views/DashboardView.vue') },
  { path: '/wallets', name: 'wallets', component: () => import('../views/WalletsView.vue') },
  { path: '/transactions', name: 'transactions', component: () => import('../views/TransactionsView.vue') },
  { path: '/budgets', name: 'budgets', component: () => import('../views/BudgetsView.vue') },
  { path: '/bills', name: 'bills', component: () => import('../views/BillsView.vue') },
  { path: '/sheets', name: 'sheets', component: () => import('../views/GoogleSheetsSyncView.vue') },
]

export default createRouter({
  history: createWebHistory(),
  routes,
})
