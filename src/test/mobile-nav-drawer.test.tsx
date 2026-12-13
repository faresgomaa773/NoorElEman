import { describe, it, expect } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { Navbar } from "@/components/Navbar";

const renderNavbar = () =>
  render(
    <MemoryRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
      <Navbar />
    </MemoryRouter>
  );

const trigger = () => screen.getByRole("button", { name: "القائمة" });

describe("mobile navigation drawer", () => {
  it("opens from the header trigger and marks itself as a modal dialog", async () => {
    renderNavbar();
    expect(trigger()).toHaveAttribute("aria-expanded", "false");

    fireEvent.click(trigger());

    const drawer = await screen.findByRole("dialog", { name: "نور الإيمان" });
    expect(drawer).toHaveAttribute("aria-modal", "true");
    expect(trigger()).toHaveAttribute("aria-expanded", "true");
  });

  it("moves focus into the drawer while it is open", async () => {
    renderNavbar();
    fireEvent.click(trigger());
    const drawer = await screen.findByRole("dialog", { name: "نور الإيمان" });
    expect(drawer.contains(document.activeElement)).toBe(true);
  });

  it("keeps every drawer link at least 44px tall", async () => {
    renderNavbar();
    fireEvent.click(trigger());
    const drawer = await screen.findByRole("dialog", { name: "نور الإيمان" });
    const links = Array.from(drawer.querySelectorAll("a"));
    expect(links.length).toBeGreaterThan(0);
    for (const link of links) {
      // Either an explicit 44px height or a 44px minimum, never a bare text row.
      expect(link.className).toMatch(/\b(min-h-11|h-11)\b/);
    }
  });

  it("closes on Escape and returns focus to the trigger", async () => {
    renderNavbar();
    fireEvent.click(trigger());
    await screen.findByRole("dialog", { name: "نور الإيمان" });

    fireEvent.keyDown(document, { key: "Escape" });

    await waitFor(() => expect(screen.queryByRole("dialog", { name: "نور الإيمان" })).toBeNull());
    expect(trigger()).toHaveAttribute("aria-expanded", "false");
    expect(document.activeElement).toBe(trigger());
  });

  it("closes when the backdrop is clicked", async () => {
    renderNavbar();
    fireEvent.click(trigger());
    await screen.findByRole("dialog", { name: "نور الإيمان" });

    fireEvent.click(screen.getByTestId("mobile-nav-backdrop"));

    await waitFor(() => expect(screen.queryByRole("dialog", { name: "نور الإيمان" })).toBeNull());
  });

  it("closes from its own close button", async () => {
    renderNavbar();
    fireEvent.click(trigger());
    await screen.findByRole("dialog", { name: "نور الإيمان" });

    fireEvent.click(screen.getByRole("button", { name: "إغلاق القائمة" }));

    await waitFor(() => expect(screen.queryByRole("dialog", { name: "نور الإيمان" })).toBeNull());
  });
});
