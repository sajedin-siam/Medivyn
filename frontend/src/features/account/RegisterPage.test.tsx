import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it } from 'vitest'
import { RegisterPage } from './RegisterPage'

// no per-keystroke delay: typing a whole form char by char was slow enough to time out on a busy machine
const user = userEvent.setup({ delay: null })

const setup = () => render(
  <QueryClientProvider client={new QueryClient()}>
    <MemoryRouter><RegisterPage /></MemoryRouter>
  </QueryClientProvider>,
)

describe('RegisterPage', () => {
  it('shows field errors instead of submitting an invalid form', async () => {
    setup()
    await user.click(screen.getByRole('button', { name: 'Create account' }))
    expect(await screen.findByText('Enter your full name')).toBeInTheDocument()
    expect(screen.getByText('Enter a valid email address')).toBeInTheDocument()
  })

  it('directs a completed preview to the existing demo accounts', async () => {
    setup()
    await user.type(screen.getByLabelText(/^Full name/), 'Example Patient')
    await user.type(screen.getByLabelText(/^Email/), 'preview@example.com')
    await user.type(screen.getByLabelText(/^Password/), 'secret123')
    await user.type(screen.getByLabelText(/^Confirm password/), 'secret123')
    await user.click(screen.getByRole('button', { name: 'Create account' }))
    expect(await screen.findByRole('heading', { name: 'Registration preview complete' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Go to demo sign-in' })).toHaveAttribute('href', '/login')
    expect(screen.queryByText('You can now sign in.')).not.toBeInTheDocument()
  })

  it('shows a pending doctor registration in the preview', async () => {
    setup()
    await user.click(screen.getByText('Doctor'))
    await user.type(screen.getByLabelText(/^Full name/), 'Dr. Test Person')
    await user.type(screen.getByLabelText(/^Email/), 'newdoc@example.com')
    await user.type(screen.getByLabelText(/^Specialty/), 'Dermatology')
    await user.type(screen.getByLabelText(/^Password/), 'secret123')
    await user.type(screen.getByLabelText(/^Confirm password/), 'secret123')
    await user.click(screen.getByRole('button', { name: 'Create account' }))
    expect(await screen.findByText(/Doctor approval is pending in this preview/)).toBeInTheDocument()
  })
})
