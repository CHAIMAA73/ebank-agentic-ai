import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-client-space',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './client-space.html',
  styleUrl: './client-space.css'
})
export class ClientSpace {}
