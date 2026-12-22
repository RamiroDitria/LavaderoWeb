import type { RolUsuario } from '../auth/types'

export interface UsuarioAdmin {
  id: number
  username: string
  nombre: string
  rol: RolUsuario
  activo: boolean
}

export interface CrearUsuarioInput {
  username: string
  password: string
  nombre: string
  rol: RolUsuario
}
