import { apiRequest } from './client.js'

export const getBackendHealth = () => apiRequest('/system/health')
