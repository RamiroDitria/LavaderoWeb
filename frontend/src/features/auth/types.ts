export type RolUsuario = 'DUENO' | 'ENCARGADO' | 'EMPLEADO'

export interface Usuario {
  username: string
  nombre: string
  rol: RolUsuario
  lavaderoNombre: string
}
