import { TestBed } from '@angular/core/testing';
import { Component } from '@angular/core';
import { Router, provideRouter } from '@angular/router';

import { AppComponent } from './app.component';

@Component({ template: '' })
class EmptyComponent {}

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [provideRouter([{ path: '', component: EmptyComponent }])],
    })
      .compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(AppComponent);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('should render brand', async () => {
    const fixture = TestBed.createComponent(AppComponent);
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('.brand')?.textContent).toContain('Nyugtakezelő');
  });

  it('a "Nyugták" menüpont lapozott/rendezett lista URL-nél is aktív', async () => {
    const fixture = TestBed.createComponent(AppComponent);
    await TestBed.inject(Router).navigateByUrl('/?page=2&sort=grossTotal');
    await fixture.whenStable();

    const listLink = Array.from((fixture.nativeElement as HTMLElement).querySelectorAll('nav a')).find((a) =>
      a.textContent?.includes('Nyugták'),
    );
    expect(listLink?.classList).toContain('active');
  });
});
